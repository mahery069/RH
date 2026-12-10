package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.ProformaSaisieDto;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.repository.*;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProformaService {

    private final ConsultationRepository consultationRepo;
    private final ConsultationFournisseurRepository cfRepo;
    private final ProformaRepository proformaRepo;
    private final DemandeAchatQueryPort daPort;
    private final ParametreService parametres;
    private final JournalService journal;
    private final DocumentService documentService;

    @Transactional
    public Proforma enregistrer(Long idConsultation, Long idFournisseur, ProformaSaisieDto dto) {
        Consultation c = consultationRepo.findById(idConsultation)
                .orElseThrow(() -> new RegleMetierException("Consultation introuvable."));
        if (c.getStatut() != StatutConsultation.OUVERTE) {
            throw new RegleMetierException("La consultation n'est plus ouverte : saisie impossible.");
        }
        ConsultationFournisseur cf = cfRepo.findByConsultationIdAndFournisseurId(idConsultation, idFournisseur)
                .orElseThrow(() -> new RegleMetierException("Ce fournisseur n'a pas été consulté."));
        if (proformaRepo.existsByConsultationIdAndFournisseurId(idConsultation, idFournisseur)) {
            throw new RegleMetierException("Un pro-forma a déjà été saisi pour ce fournisseur.");
        }
        verifierEntete(dto);

        var da = daPort.trouverApprouvee(c.getIdDa())
                .orElseThrow(() -> new RegleMetierException("La demande d'achat n'est plus approuvée."));
        Set<Long> idsLignesDa = da.lignes().stream()
                .map(DemandeAchatQueryPort.LigneDa::idLigne).collect(Collectors.toSet());
        BigDecimal tvaDefaut = parametres.getDecimal("TVA_TAUX_DEFAUT").orElse(BigDecimal.valueOf(20));

        Proforma p = new Proforma();
        p.setConsultation(c);
        p.setFournisseur(cf.getFournisseur());
        p.setReferenceFournisseur(dto.referenceFournisseur());
        p.setDateOffre(dto.dateOffre() != null ? dto.dateOffre() : LocalDate.now());
        p.setValiditeJusquAu(dto.validiteJusquAu());
        p.setDelaiLivraisonJ(dto.delaiLivraisonJ());
        p.setDateLivraisonPrevue(p.getDateOffre().plusDays(dto.delaiLivraisonJ()));
        p.setDelaiPaiementJ(dto.delaiPaiementJ());
        p.setConditions(dto.conditions());
        p.setStatut(StatutProforma.RECUE);

        BigDecimal totalHt = BigDecimal.ZERO;
        for (ProformaSaisieDto.LigneSaisie l : dto.lignes()) {
            if (l.idDaLigne() == null || !idsLignesDa.contains(l.idDaLigne())) {
                throw new RegleMetierException("Une ligne du pro-forma ne correspond à aucune ligne de la DA.");
            }
            if (l.quantite() == null || l.quantite().signum() <= 0) {
                throw new RegleMetierException("La quantité de chaque ligne doit être supérieure à 0.");
            }
            if (l.prixUnitaire() == null || l.prixUnitaire().signum() <= 0) {
                throw new RegleMetierException("Le prix unitaire de chaque ligne doit être supérieur à 0.");
            }
            ProformaLigne pl = new ProformaLigne();
            pl.setProforma(p);
            pl.setIdDaLigne(l.idDaLigne());
            pl.setIdArticle(l.idArticle());
            pl.setQuantite(l.quantite());
            pl.setPrixUnitaire(l.prixUnitaire());
            pl.setTauxTva(l.tauxTva() != null ? l.tauxTva() : tvaDefaut);
            pl.setQualiteNote(l.qualiteNote());
            p.getLignes().add(pl);
            totalHt = totalHt.add(l.quantite().multiply(l.prixUnitaire()));
        }
        p.setMontantHt(totalHt.setScale(2, RoundingMode.HALF_UP));

        Proforma saved = proformaRepo.save(p);
        cf.setARepondu(true);
        cfRepo.save(cf);
        journal.enregistrer("PROFORMA", saved.getId(), "SAISIE", null, "RECUE",
                cf.getFournisseur().getCode() + " : " + saved.getMontantHt() + " Ar HT");
        return saved;
    }

    @Transactional
    public void joindrePieceJointe(Long idProforma, MultipartFile fichier) {
        Proforma p = proformaRepo.findById(idProforma)
                .orElseThrow(() -> new RegleMetierException("Pro-forma introuvable."));
        if (fichier == null || fichier.isEmpty()) {
            throw new RegleMetierException("Le fichier est vide.");
        }
        documentService.deposer(fichier, TypeDocument.PROFORMA, "PROFORMA", p.getId());
        journal.enregistrer("PROFORMA", idProforma, "PIECE_JOINTE", null, null, fichier.getOriginalFilename());
    }

    /** Un pro-forma expiré ne peut pas être retenu. Appelé après la décision (Bloc C). */
    @Transactional
    public void retenir(Long idProforma) {
        Proforma p = proformaRepo.findById(idProforma)
                .orElseThrow(() -> new RegleMetierException("Pro-forma introuvable."));
        if (p.estExpire()) {
            throw new RegleMetierException("Ce pro-forma est expiré : il ne peut pas être retenu.");
        }
        if (p.getStatut() == StatutProforma.ECARTEE) {
            throw new RegleMetierException("Ce pro-forma a été écarté.");
        }
        for (Proforma autre : proformaRepo.findByConsultationId(p.getConsultation().getId())) {
            if (!autre.getId().equals(idProforma) && autre.getStatut() == StatutProforma.RECUE) {
                autre.setStatut(StatutProforma.ECARTEE);
            }
        }
        p.setStatut(StatutProforma.RETENUE);
        journal.enregistrer("PROFORMA", idProforma, "RETENU", "RECUE", "RETENUE", null);
    }

    private void verifierEntete(ProformaSaisieDto dto) {
        if (dto == null) throw new RegleMetierException("Le pro-forma est vide.");
        if (dto.validiteJusquAu() == null || dto.validiteJusquAu().isBefore(LocalDate.now())) {
            throw new RegleMetierException("Le pro-forma est déjà expiré ou sans date de validité.");
        }
        if (dto.delaiLivraisonJ() == null || dto.delaiLivraisonJ() < 0) {
            throw new RegleMetierException("Le délai de livraison est obligatoire (0 ou plus).");
        }
        if (dto.delaiPaiementJ() == null || dto.delaiPaiementJ() < 0) {
            throw new RegleMetierException("Le délai de paiement est obligatoire (0 = comptant).");
        }
        if (dto.lignes() == null || dto.lignes().isEmpty()) {
            throw new RegleMetierException("Le pro-forma doit contenir au moins une ligne.");
        }
    }
}
