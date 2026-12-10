package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.fournisseur.dto.ConsultationDetailVue;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.repository.*;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ConsultationService {

    private static final Set<String> ROLES_FINANCE = Set.of("FINANCE", "CHEF_COMPTABLE", "DIRECTEUR_FINANCIER");

    private final ConsultationRepository consultationRepo;
    private final ConsultationFournisseurRepository cfRepo;
    private final ProformaRepository proformaRepo;
    private final FournisseurRepository fournisseurRepo;
    private final DemandeAchatQueryPort daPort;
    private final SequenceNumerotationService numerotation;
    private final JournalService journal;
    private final UtilisateurCourant utilisateurCourant;
    private final EmailService email;
    private final JetonPortailService jetons;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Transactional
    public Consultation lancer(Long idDa, List<Long> idsFournisseurs, LocalDate dateLimite) {
        if (idsFournisseurs == null || idsFournisseurs.isEmpty()) {
            throw new RegleMetierException("Choisissez au moins un fournisseur à consulter.");
        }
        daPort.trouverApprouvee(idDa).orElseThrow(() ->
                new RegleMetierException("La demande d'achat n'existe pas ou n'est pas approuvée."));
        if (dateLimite == null || dateLimite.isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date limite de réponse doit être aujourd'hui ou plus tard.");
        }
        if (consultationRepo.existsByIdDaAndStatutIn(idDa,
                List.of(StatutConsultation.OUVERTE, StatutConsultation.EN_ATTENTE))) {
            throw new RegleMetierException("Une consultation est déjà en cours pour cette demande d'achat.");
        }

        List<Fournisseur> fournisseurs = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(idsFournisseurs)) {
            Fournisseur f = fournisseurRepo.findById(id)
                    .orElseThrow(() -> new RegleMetierException("Fournisseur " + id + " introuvable."));
            if (!f.isEstActif()) {
                throw new RegleMetierException("Le fournisseur " + f.getRaisonSociale() + " est inactif.");
            }
            fournisseurs.add(f);
        }

        Consultation c = new Consultation();
        c.setReference(numerotation.genererNumero("CONS"));
        c.setIdDa(idDa);
        c.setDateLancement(LocalDate.now());
        c.setDateLimiteReponse(dateLimite);
        c.setStatut(StatutConsultation.OUVERTE);
        c = consultationRepo.save(c);

        for (Fournisseur f : fournisseurs) inviter(c, f);
        journal.enregistrer("CONSULTATION", c.getId(), "LANCEMENT", null, "OUVERTE",
                fournisseurs.size() + " fournisseur(s) consulté(s)");
        return c;
    }

    @Transactional
    public void ajouterFournisseur(Long idConsultation, Long idFournisseur) {
        Consultation c = charger(idConsultation);
        if (c.getStatut() != StatutConsultation.OUVERTE) {
            throw new RegleMetierException("La consultation n'est plus ouverte.");
        }
        if (cfRepo.findByConsultationIdAndFournisseurId(idConsultation, idFournisseur).isPresent()) {
            throw new RegleMetierException("Ce fournisseur est déjà consulté.");
        }
        Fournisseur f = fournisseurRepo.findById(idFournisseur)
                .orElseThrow(() -> new RegleMetierException("Fournisseur introuvable."));
        if (!f.isEstActif()) throw new RegleMetierException("Le fournisseur est inactif.");
        inviter(c, f);
        journal.enregistrer("CONSULTATION", idConsultation, "AJOUT_FOURNISSEUR", null, null, f.getRaisonSociale());
    }

    /** Exception « fournisseur unique » : réservée à la Finance, avec motif. */
    @Transactional
    public void autoriserFournisseurUnique(Long idConsultation, String motif) {
        if (!ROLES_FINANCE.contains(String.valueOf(utilisateurCourant.getRole()))) {
            throw new RegleMetierException("Seule la Finance peut autoriser un fournisseur unique.");
        }
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Un motif est obligatoire pour l'exception fournisseur unique.");
        }
        Consultation c = charger(idConsultation);
        c.setMotifExceptionFournisseurUnique(motif);
        journal.enregistrer("CONSULTATION", idConsultation, "EXCEPTION_FOURNISSEUR_UNIQUE", null, null, motif);
    }

    @Transactional(readOnly = true)
    public Consultation charger(Long id) {
        return consultationRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Consultation introuvable."));
    }

    @Transactional(readOnly = true)
    public Page<Consultation> lister(Pageable pageable) {
        return consultationRepo.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public ConsultationDetailVue detail(Long id) {
        Consultation c = charger(id);
        var da = daPort.trouverApprouvee(c.getIdDa());
        var invites = cfRepo.findByConsultationId(id).stream()
                .map(cf -> new ConsultationDetailVue.InviteVue(cf.getFournisseur().getId(),
                        cf.getFournisseur().getRaisonSociale(), cf.isARepondu()))
                .toList();
        var proformas = proformaRepo.findByConsultationId(id).stream()
                .map(p -> new ConsultationDetailVue.ProformaVue(p.getId(), p.getFournisseur().getId(),
                        p.getFournisseur().getRaisonSociale(), p.getMontantHt(), p.montantTtc(),
                        p.getDelaiLivraisonJ(), p.getDelaiPaiementJ(), p.getValiditeJusquAu(),
                        p.estExpire(), p.getStatut()))
                .toList();
        return new ConsultationDetailVue(c, da.map(DemandeAchatQueryPort.DaApprouvee::reference).orElse("?"),
                invites, proformas, da.map(DemandeAchatQueryPort.DaApprouvee::lignes).orElse(List.of()));
    }

    private void inviter(Consultation c, Fournisseur f) {
        ConsultationFournisseur cf = new ConsultationFournisseur();
        cf.setConsultation(c);
        cf.setFournisseur(f);
        cf.setDateEnvoi(LocalDate.now());
        cfRepo.save(cf);

        // WOW 2 bis : lien sécurisé vers le portail fournisseur
        if (f.getEmail() != null && !f.getEmail().isBlank()) {
            String jeton = jetons.generer(c.getId(), f.getId());
            String lien = baseUrl + "/portail/fournisseur?jeton=" + jeton;
            email.envoyerHtml(f.getEmail(),
                    "Consultation " + c.getReference() + " - proposition de prix demandée",
                    "<p>Bonjour,</p>"
                    + "<p>Vous êtes consulté pour la demande d'achat n° " + c.getIdDa()
                    + " (référence consultation " + c.getReference() + ").</p>"
                    + "<p>Merci de saisir votre offre (prix, délais) via ce lien sécurisé :<br>"
                    + "<a href=\"" + lien + "\">" + lien + "</a></p>"
                    + "<p>Ce lien expire selon la durée configurée des jetons.</p>");
        }
    }
}
