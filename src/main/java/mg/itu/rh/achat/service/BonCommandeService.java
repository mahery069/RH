package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.LigneBonCommande;
import mg.itu.rh.achat.model.StatutBonCommande;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.LigneBonCommandeRepository;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BonCommandeService {

    private final BonCommandeRepository repository;
    private final LigneBonCommandeRepository ligneRepository;
    private final DemandeAchatRepository demandeRepo;
    private final FournisseurRepository fournisseurRepo;
    private final SequenceNumerotationService sequenceService;

    @Transactional
    public BonCommande creerDepuisDemande(Long idDemande, Long idFournisseur) {
        DemandeAchat demande = demandeRepo.findById(idDemande)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        if (demande.getStatut() != mg.itu.rh.achat.model.StatutDemandeAchat.VALIDEE_DG) {
            throw new IllegalStateException("Seule une demande validée par la DG peut être convertie en BC");
        }

        Fournisseur fournisseur = fournisseurRepo.findById(idFournisseur)
                .orElseThrow(() -> new IllegalArgumentException("Fournisseur non trouvé"));

        // Générer la référence du BC
        String reference = sequenceService.genererNumero("BC");

        BonCommande bc = new BonCommande();
        bc.setReference(reference);
        bc.setDemandeAchat(demande);
        bc.setFournisseur(fournisseur);
        bc.setStatut(StatutBonCommande.BROUILLON);
        bc.setDateCommande(LocalDate.now());
        bc.setVersion(1);

        // Copier les lignes de la demande vers le BC
        List<LigneBonCommande> lignesBC = demande.getLignes().stream()
                .map(ligneDA -> {
                    LigneBonCommande ligneBC = new LigneBonCommande();
                    ligneBC.setDesignation(ligneDA.getDesignation());
                    ligneBC.setQuantite(ligneDA.getQuantite());
                    ligneBC.setPrixUnitaire(ligneDA.getPrixUnitaireEstime());
                    ligneBC.setQuantiteLivree(0);
                    ligneBC.setQuantiteFacturee(0);
                    ligneBC.setLigneDemandeAchat(ligneDA);
                    return ligneBC;
                })
                .collect(Collectors.toList());

        // Sauvegarder le BC
        BonCommande savedBC = repository.save(bc);

        // Sauvegarder les lignes
        for (LigneBonCommande ligne : lignesBC) {
            ligne.setBonCommande(savedBC);
            ligneRepository.save(ligne);
            savedBC.addLigne(ligne);
        }

        // Mettre à jour le statut de la demande
        demande.setStatut(mg.itu.rh.achat.model.StatutDemandeAchat.CONVERTIE_EN_BC);
        demandeRepo.save(demande);

        return savedBC;
    }

    @Transactional
    public BonCommande envoyer(Long id) {
        BonCommande bc = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() != StatutBonCommande.BROUILLON) {
            throw new IllegalStateException("Le BC doit être en brouillon pour être envoyé");
        }

        bc.setStatut(StatutBonCommande.ENVOYE);

        return repository.save(bc);
    }

    @Transactional
    public BonCommande accepter(Long id) {
        BonCommande bc = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() != StatutBonCommande.ENVOYE) {
            throw new IllegalStateException("Le BC doit être envoyé pour être accepté");
        }

        bc.setStatut(StatutBonCommande.ACCEPTE);

        return repository.save(bc);
    }

    @Transactional
    public BonCommande rejeter(Long id) {
        BonCommande bc = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() != StatutBonCommande.ENVOYE) {
            throw new IllegalStateException("Le BC doit être envoyé pour être rejeté");
        }

        bc.setStatut(StatutBonCommande.REJETE);

        return repository.save(bc);
    }

    @Transactional
    public BonCommande annuler(Long id) {
        BonCommande bc = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() == StatutBonCommande.ANNULE || 
            bc.getStatut() == StatutBonCommande.TOTALEMENT_LIVRE) {
            throw new IllegalStateException("Ce BC ne peut pas être annulé");
        }

        bc.setStatut(StatutBonCommande.ANNULE);

        return repository.save(bc);
    }

    @Transactional
    public BonCommande marquerLivraisonPartielle(Long id) {
        BonCommande bc = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() != StatutBonCommande.ACCEPTE) {
            throw new IllegalStateException("Le BC doit être accepté pour marquer une livraison");
        }

        bc.setStatut(StatutBonCommande.PARTIELLEMENT_LIVRE);

        return repository.save(bc);
    }

    @Transactional
    public BonCommande marquerLivraisonTotale(Long id) {
        BonCommande bc = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() != StatutBonCommande.ACCEPTE && 
            bc.getStatut() != StatutBonCommande.PARTIELLEMENT_LIVRE) {
            throw new IllegalStateException("Le BC doit être accepté pour marquer une livraison totale");
        }

        bc.setStatut(StatutBonCommande.TOTALEMENT_LIVRE);

        return repository.save(bc);
    }

    public BonCommande findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<BonCommande> findAll() {
        return repository.findAll();
    }

    public List<BonCommande> findByStatut(StatutBonCommande statut) {
        return repository.findByStatut(statut);
    }

    public List<BonCommande> findByDemandeAchat(Long idDemande) {
        return repository.findByDemandeAchatId(idDemande);
    }
}
