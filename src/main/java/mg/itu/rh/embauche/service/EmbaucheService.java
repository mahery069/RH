package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.model.*;
import mg.itu.rh.embauche.port.CandidatureInfo;
import mg.itu.rh.embauche.port.ContratPort;
import mg.itu.rh.embauche.port.RecrutementPort;
import mg.itu.rh.embauche.repository.EmployeRepository;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 2.4 - Conversion Candidat vers Employe.
 *
 * MANDATORY : ne s'execute que dans la transaction de
 * ReponseService.accepter(). Employe, matricule,
 * contrat, affectation, onboarding et statut de la candidature sont crees
 * ensemble ou pas du tout (M3-RG08).
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class EmbaucheService {

    private final PropositionEmbaucheRepository propositionRepo;
    private final EmployeRepository employeRepo;
    private final MatriculeService matriculeService;
    private final RecrutementPort recrutement;
    private final ContratPort contratPort;
    private final UtilisateurRepository utilisateurRepo;
    private final RoleRepository roleRepo;
    private final JournalService journal;
    private final NotificationService notifications;

    public Employe convertirEnEmploye(Long idProposition) {
        PropositionEmbauche p = propositionRepo.findById(idProposition)
                .orElseThrow(() -> new RegleMetierException("Proposition introuvable : " + idProposition));
        if (p.getStatut() != StatutPropositionEnum.ACCEPTEE) {
            throw new RegleMetierException("Seule une proposition ACCEPTEE peut etre convertie en employe");
        }
        if (p.getEmploye() != null) {
            throw new RegleMetierException(
                    "Cette proposition a deja ete convertie (" + p.getEmploye().getMatricule() + ")");
        }
        boolean bloquante = p.getReponses().stream().anyMatch(ReponseCondition::isBloquante);
        if (bloquante && (p.getMotifDerogation() == null || p.getMotifDerogation().isBlank())) {
            throw new RegleMetierException("Une condition obligatoire n'est pas satisfaite et aucune decision motivee "
                    + "de la RH n'a ete enregistree (M3-RG06)");
        }
        CandidatureInfo c = recrutement.trouverCandidature(p.getIdCandidature())
                .orElseThrow(() -> new RegleMetierException("Candidature introuvable : " + p.getIdCandidature()));

        Employe e = dossierEmploye(p, c);

        // Module 4 : appels dans la meme transaction
        Long idContrat = contratPort.creerContratInitial(e.getId(), p.getPoste().getId(), p.getTypeContrat(),
                p.getDateDebutPrevue(), p.getSalairePropose(), p.getId());
        Long idAffectation = contratPort.creerAffectation(e.getId(), p.getPoste().getId(), p.getDateDebutPrevue(),
                idContrat);

        p.setEmploye(e);
        propositionRepo.save(p);
        recrutement.marquerAcceptee(p.getIdCandidature());
        lierCompteUtilisateur(e);

        journal.enregistrer("EMPLOYE", e.getId(), "CONVERSION", null, e.getStatut().name(),
                "Proposition " + p.getReference() + " : contrat " + idContrat + " (" + p.getTypeContrat()
                        + "), affectation " + idAffectation + " sur " + p.getPoste().getCode());
        notifications.notifierRole("RH", "Nouvel employe " + e.getMatricule() + " - " + e.getNomComplet()
                + " : onboarding a suivre", "/employes/" + e.getId());

        verifierEffectifAtteint(p);
        return e;
    }

    /**
     * Nouveau dossier ; un ancien salarie (SORTI ou INACTIF) est reembauche sur son
     * dossier existant (F7).
     */
    private Employe dossierEmploye(PropositionEmbauche p, CandidatureInfo c) {
        Employe existant = employeRepo.findByIdCandidat(p.getIdCandidat()).orElse(null);
        if (existant != null) {
            if (existant.getStatut() == StatutEmployeEnum.ACTIF) {
                throw new RegleMetierException("Ce candidat est deja employe actif (matricule "
                        + existant.getMatricule() + ") : une nouvelle embauche n'est pas possible");
            }
            StatutEmployeEnum ancien = existant.getStatut();
            existant.setStatut(StatutEmployeEnum.ACTIF);
            existant.setDateEmbauche(p.getDateDebutPrevue());
            employeRepo.save(existant);
            journal.enregistrer("EMPLOYE", existant.getId(), "REEMBAUCHE", ancien.name(),
                    StatutEmployeEnum.ACTIF.name(), "Matricule conserve " + existant.getMatricule());
            return existant;
        }

        // M3-RG09 : on copie l'identite, le candidat du module 2 n'est pas modifie
        Employe e = new Employe();
        e.setMatricule(matriculeService.generer());
        e.setIdCandidat(c.idCandidat());
        e.setNom(c.nom());
        e.setPrenom(c.prenom());
        e.setDateNaissance(c.dateNaissance());
        e.setEmail(c.email());
        e.setTelephone(c.telephone());
        e.setAdresse(c.adresse());
        e.setDateEmbauche(p.getDateDebutPrevue());
        e.setStatut(StatutEmployeEnum.ACTIF);
        employeRepo.save(e);
        employeRepo.flush();
        journal.enregistrer("EMPLOYE", e.getId(), "CREER", null, StatutEmployeEnum.ACTIF.name(),
                "Matricule " + e.getMatricule());
        return e;
    }

    /** Si le candidat avait un compte (module 0), il devient un compte employe. */
    private void lierCompteUtilisateur(Employe e) {
        Long idCandidat = e.getIdCandidat();
        if (idCandidat == null) {
            return;
        }
        for (Utilisateur u : utilisateurRepo.findAll((r, q, cb) -> cb.equal(r.get("idCandidat"), idCandidat))) {
            u.setIdEmploye(e.getId());
            roleRepo.findByCode("EMPLOYE").ifPresent(u::setRole);
            utilisateurRepo.save(u);
        }
    }

    /**
     * M3-RG10 : les places pourvues = propositions ACCEPTEE de la demande.
     * Effectif atteint : le module 2 cloture l'offre et notifie les autres
     * candidats en cours.
     */
    private void verifierEffectifAtteint(PropositionEmbauche p) {
        DemandeRecrutement d = p.getDemande();
        long pourvues = propositionRepo.countByDemandeIdAndStatut(d.getId(), StatutPropositionEnum.ACCEPTEE);
        journal.enregistrer("DEMANDE", d.getId(), "PLACE_POURVUE", null, null,
                pourvues + " / " + d.getEffectifDemande() + " place(s) pourvue(s)");
        if (pourvues < d.getEffectifDemande()) {
            return;
        }
        if (p.getIdOffre() != null) {
            recrutement.cloturerOffre(p.getIdOffre(), "Effectif atteint pour la demande " + d.getReference());
        }
        journal.enregistrer("DEMANDE", d.getId(), "EFFECTIF_ATTEINT", null, null,
                pourvues + " / " + d.getEffectifDemande());
        notifications.notifier(d.getIdDemandeur(), "Recrutement termine pour " + d.getReference()
                + " : " + pourvues + " place(s) pourvue(s)", "/demandes/" + d.getId());
    }
}
