package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.LigneBonCommande;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.LigneBonCommandeRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.finance.dto.FactureForm;
import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.model.LigneFacture;
import mg.itu.rh.finance.model.StatutFacture;
import mg.itu.rh.finance.repository.FactureRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Service principal factures fournisseur (package finance = M4 Larissa).
 * S'appuie sur SequenceNumerotationService et les BC de achat.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FactureFinanceService {

    @Qualifier("factureFinanceRepository")
    private final FactureRepository factureRepo;
    private final BonCommandeRepository bcRepo;
    private final LigneBonCommandeRepository ligneBcRepo;
    private final FournisseurRepository fournisseurRepo;
    private final RapprochementTroisPiecesService rapprochement;
    private final SequenceNumerotationService sequenceService;
    private final ParametreService parametreService;
    private final JournalService journal;

    public Page<Facture> lister(Specification<Facture> spec, Pageable pageable) {
        return factureRepo.findAll(spec, pageable);
    }

    public Facture trouver(Long id) {
        return factureRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable : " + id));
    }

    public Facture creer(FactureForm form) {
        Fournisseur fournisseur = fournisseurRepo.findById(form.getIdFournisseur())
                .orElseThrow(() -> new RegleMetierException("Fournisseur introuvable"));

        // Anti-doublon simple : même fournisseur + même n° fournisseur
        List<Facture> existantes = factureRepo.findAll().stream()
                .filter(f -> f.getFournisseur() != null
                        && f.getFournisseur().getId().equals(form.getIdFournisseur())
                        && form.getNumeroFactureFournisseur().equalsIgnoreCase(
                        f.getNumeroFactureFournisseur() != null ? f.getNumeroFactureFournisseur() : ""))
                .toList();
        if (!existantes.isEmpty()) {
            throw new RegleMetierException(
                    "Facture fournisseur « " + form.getNumeroFactureFournisseur()
                            + " » déjà saisie pour ce fournisseur");
        }

        if (form.getLignes() == null || form.getLignes().isEmpty()) {
            throw new RegleMetierException("Au moins une ligne est obligatoire");
        }

        Facture f = new Facture();
        f.setReference(sequenceService.genererNumero("FAC"));
        f.setNumeroFactureFournisseur(form.getNumeroFactureFournisseur().trim());
        f.setFournisseur(fournisseur);
        f.setDateFacture(form.getDateFacture());
        f.setDateReception(LocalDate.now());
        f.setStatut(StatutFacture.REÇUE);
        f.setMontantPaye(BigDecimal.ZERO);

        BigDecimal tauxDefaut = form.getTauxTva() != null ? form.getTauxTva()
                : parametreService.getDecimal("TVA_TAUX_DEFAUT").orElse(new BigDecimal("20"));
        f.setTauxTva(tauxDefaut);

        if (form.getIdBonCommande() != null) {
            BonCommande bc = bcRepo.findById(form.getIdBonCommande())
                    .orElseThrow(() -> new RegleMetierException("BC introuvable"));
            f.setBonCommande(bc);
            // Échéance = date facture + délai paiement BC si disponible, sinon +30 j
            int delai = 30;
            try {
                // si le BC a un champ delai, l'utiliser — sinon défaut
                if (bc.getClass().getMethod("getDelaiPaiementJours") != null) {
                    Object d = bc.getClass().getMethod("getDelaiPaiementJours").invoke(bc);
                    if (d instanceof Integer) delai = (Integer) d;
                }
            } catch (Exception ignored) {
            }
            f.setDateEcheance(form.getDateEcheance() != null
                    ? form.getDateEcheance()
                    : form.getDateFacture().plusDays(delai));
        } else {
            f.setDateEcheance(form.getDateEcheance() != null
                    ? form.getDateEcheance()
                    : form.getDateFacture().plusDays(30));
        }

        for (FactureForm.LigneForm lf : form.getLignes()) {
            LigneFacture ligne = new LigneFacture();
            ligne.setDesignation(lf.getDesignation());
            ligne.setQuantite(lf.getQuantite());
            ligne.setPrixUnitaireHt(lf.getPrixUnitaireHt());
            ligne.setTauxTva(lf.getTauxTva() != null ? lf.getTauxTva() : tauxDefaut);
            ligne.setFacture(f);
            f.getLignes().add(ligne);
        }

        f.calculerTotaux();
        factureRepo.save(f);

        journal.enregistrer("FACTURE", f.getId(), "CREATION",
                null, f.getReference(), "TTC=" + f.getMontantTtc());
        return f;
    }

    /**
     * Pré-remplit les lignes depuis un BC (prix historiques du BC).
     */
    public FactureForm prefillDepuisBc(Long idBc) {
        BonCommande bc = bcRepo.findById(idBc)
                .orElseThrow(() -> new RegleMetierException("BC introuvable"));
        List<LigneBonCommande> lignes = ligneBcRepo.findByBonCommandeId(idBc);

        FactureForm form = new FactureForm();
        form.setIdBonCommande(idBc);
        if (bc.getFournisseur() != null) {
            form.setIdFournisseur(bc.getFournisseur().getId());
        }
        form.setDateFacture(LocalDate.now());
        for (LigneBonCommande l : lignes) {
            FactureForm.LigneForm lf = new FactureForm.LigneForm();
            lf.setIdLigneBonCommande(l.getId());
            lf.setDesignation(l.getDesignation());
            // Quantité restante à facturer
            int dejaFacturee = l.getQuantiteFacturee() != null ? l.getQuantiteFacturee() : 0;
            int qte = Math.max(0, l.getQuantite() - dejaFacturee);
            lf.setQuantite(qte);
            lf.setPrixUnitaireHt(l.getPrixUnitaire());
            form.getLignes().add(lf);
        }
        return form;
    }

    public Facture rapprocher(Long id) {
        return rapprochement.appliquer(id);
    }

    public Facture valider(Long id) {
        return rapprochement.valider(id);
    }
}
