package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.Facture;
import mg.itu.rh.achat.model.LigneFacture;
import mg.itu.rh.achat.model.StatutFacture;
import mg.itu.rh.achat.repository.FactureRepository;
import mg.itu.rh.achat.repository.LigneFactureRepository;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FactureService {

    @Qualifier("factureAchatRepository")
    private final FactureRepository repository;
    @Qualifier("achatLigneFactureRepository")
    private final LigneFactureRepository ligneRepository;
    private final BonCommandeRepository bcRepo;
    private final BonReceptionRepository brRepo;
    private final SequenceNumerotationService sequenceService;

    @Transactional
    public Facture creerDepuisBR(Long idBR, LocalDate dateFacture, String numeroFactureFournisseur) {
        BonReception br = brRepo.findById(idBR)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() != mg.itu.rh.achat.model.StatutReception.RECEPTION_COMPLETE && 
            br.getStatut() != mg.itu.rh.achat.model.StatutReception.RECEPTION_PARTIELLE) {
            throw new IllegalStateException("Le BR doit être réceptionné pour créer une facture");
        }

        // Générer la référence de la facture
        String reference = sequenceService.genererNumero("FAC");

        Facture facture = new Facture();
        facture.setReference(reference);
        facture.setBonReception(br);
        facture.setBonCommande(br.getBonCommande());
        facture.setStatut(StatutFacture.ATTENTE);
        facture.setDateFacture(dateFacture != null ? dateFacture : LocalDate.now());
        facture.setNumeroFactureFournisseur(numeroFactureFournisseur);
        
        // Calculer le montant total à partir du BC
        BigDecimal montantTotal = br.getBonCommande() != null ? br.getBonCommande().getMontantTotal() : BigDecimal.ZERO;
        facture.setMontantHT(montantTotal);
        facture.setMontantTTC(montantTotal); // Simplifié, sans TVA pour l'instant

        // Copier les lignes du BR vers la facture
        List<LigneFacture> lignesFacture = br.getLignes().stream()
                .map(ligneBR -> {
                    LigneFacture ligne = new LigneFacture();
                    ligne.setDesignation(ligneBR.getDesignation());
                    ligne.setQuantite(ligneBR.getQuantiteConforme());
                    ligne.setPrixUnitaire(ligneBR.getLigneBonCommande() != null ? 
                            ligneBR.getLigneBonCommande().getPrixUnitaire() : BigDecimal.ZERO);
                    ligne.setMontantLigne(ligne.getPrixUnitaire().multiply(BigDecimal.valueOf(ligne.getQuantite())));
                    ligne.setLigneBonReception(ligneBR);
                    return ligne;
                })
                .collect(Collectors.toList());

        // Sauvegarder la facture
        Facture savedFacture = repository.save(facture);

        // Sauvegarder les lignes
        for (LigneFacture ligne : lignesFacture) {
            ligne.setFacture(savedFacture);
            ligneRepository.save(ligne);
        }

        return savedFacture;
    }

    @Transactional
    public Facture valider(Long id) {
        Facture facture = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture non trouvée"));

        if (facture.getStatut() != StatutFacture.ATTENTE) {
            throw new IllegalStateException("La facture doit être en attente pour être validée");
        }

        facture.setStatut(StatutFacture.VALIDEE);
        facture.setDateValidation(LocalDate.now());

        return repository.save(facture);
    }

    @Transactional
    public Facture marquerPayee(Long id, LocalDate datePaiement) {
        Facture facture = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture non trouvée"));

        if (facture.getStatut() != StatutFacture.VALIDEE) {
            throw new IllegalStateException("La facture doit être validée pour être marquée payée");
        }

        facture.setStatut(StatutFacture.PAYEE);
        facture.setDatePaiement(datePaiement != null ? datePaiement : LocalDate.now());

        return repository.save(facture);
    }

    @Transactional
    public Facture rejeter(Long id, String motif) {
        Facture facture = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture non trouvée"));

        if (facture.getStatut() != StatutFacture.ATTENTE) {
            throw new IllegalStateException("La facture doit être en attente pour être rejetée");
        }

        facture.setStatut(StatutFacture.REJETEE);
        facture.setMotifRejet(motif);

        return repository.save(facture);
    }

    @Transactional
    public Facture annuler(Long id) {
        Facture facture = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Facture non trouvée"));

        if (facture.getStatut() == StatutFacture.PAYEE) {
            throw new IllegalStateException("Une facture payée ne peut pas être annulée");
        }

        facture.setStatut(StatutFacture.ANNULEE);

        return repository.save(facture);
    }

    public Facture findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<Facture> findAll() {
        return repository.findAll();
    }

    public List<Facture> findByStatut(StatutFacture statut) {
        return repository.findByStatut(statut);
    }

    public List<Facture> findByBonReception(Long idBR) {
        return repository.findByBonReceptionId(idBR);
    }

    public List<Facture> findByBonCommande(Long idBC) {
        return repository.findByBonCommandeId(idBC);
    }
}
