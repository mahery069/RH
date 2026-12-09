package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.model.LigneDemandeAchatV2;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.achat.repository.LigneDemandeAchatV2Repository;
import mg.itu.rh.socle.port.BudgetPort;
import mg.itu.rh.socle.service.ApprobationService;
import mg.itu.rh.socle.service.NumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DemandeAchatV2Service {

    private final DemandeAchatV2Repository daRepo;
    private final LigneDemandeAchatV2Repository ligneRepo;
    private final NumerotationService numerotationService;
    private final ApprobationService approbationService;
    private final BudgetPort budgetPort;

    @Transactional
    public DemandeAchatV2 creer(DemandeAchatV2 da, List<LigneDemandeAchatV2> lignes) {
        // Validation
        if (lignes == null || lignes.isEmpty()) {
            throw new IllegalArgumentException("La demande doit contenir au moins une ligne");
        }

        for (LigneDemandeAchatV2 ligne : lignes) {
            if (ligne.getQuantite() == null || ligne.getQuantite().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("La quantité doit être positive");
            }
        }

        if (da.getIdCentreCout() == null) {
            throw new IllegalArgumentException("Le centre de coût est obligatoire");
        }

        if (da.getJustification() == null || da.getJustification().trim().isEmpty()) {
            throw new IllegalArgumentException("La justification est obligatoire");
        }

        if (da.getDateSouhaitee() != null && da.getDateSouhaitee().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La date souhaitée ne peut pas être passée");
        }

        // Vérifier la nature de la demande
        if (da.getNature() == DemandeAchatV2.Nature.MATIERE_PREMIERE) {
            // TODO: Vérifier que le demandeur a le rôle ACHETEUR ou PRODUCTION
        }

        // Calculer le montant estimé
        BigDecimal montantTotal = lignes.stream()
                .map(l -> l.getPrixEstime() != null ? l.getPrixEstime().multiply(l.getQuantite()) : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        da.setMontantEstime(montantTotal);

        // Générer la référence
        String reference = numerotationService.genererNumero("DA");
        da.setReference(reference);
        da.setStatut(DemandeAchatV2.Statut.BROUILLON);

        // Sauvegarder la demande
        DemandeAchatV2 savedDa = daRepo.save(da);

        // Sauvegarder les lignes
        for (LigneDemandeAchatV2 ligne : lignes) {
            ligne.setIdDa(savedDa.getId());
            ligne.setDemandeAchat(savedDa);
            ligneRepo.save(ligne);
            savedDa.addLigne(ligne);
        }

        return daRepo.save(savedDa);
    }

    @Transactional
    public DemandeAchatV2 soumettre(Long idDA) {
        DemandeAchatV2 da = daRepo.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        if (da.getStatut() != DemandeAchatV2.Statut.BROUILLON) {
            throw new IllegalStateException("Seule une demande en brouillon peut être soumise");
        }

        // Vérifier la disponibilité budgétaire
        if (da.getIdCentreCout() != null && da.getMontantEstime() != null) {
            boolean disponible = budgetPort.verifierDisponibilite(
                    da.getIdCentreCout(), 
                    java.time.Year.now().getValue(), 
                    da.getMontantEstime()
            );
            if (!disponible) {
                throw new IllegalStateException("Budget insuffisant pour cette demande");
            }
        }

        da.setStatut(DemandeAchatV2.Statut.SOUMISE);

        // Initialiser le workflow d'approbation
        approbationService.initialiserWorkflow("DA", idDA, da.getMontantEstime());

        return daRepo.save(da);
    }

    @Transactional
    public DemandeAchatV2 approuver(Long idDA, Long approverId, String commentaire) {
        DemandeAchatV2 da = daRepo.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        // Vérifier que l'approbateur n'est pas le créateur
        if (da.getIdDemandeur() != null && da.getIdDemandeur().equals(approverId)) {
            throw new IllegalStateException("Le créateur ne peut pas approuver sa propre demande");
        }

        // Récupérer l'étape courante
        var etapeCourante = approbationService.getEtapeCourante("DA", idDA);
        if (etapeCourante == null) {
            throw new IllegalStateException("Aucune étape d'approbation en attente");
        }

        // Approuver l'étape
        approbationService.approuver(etapeCourante.getId(), approverId, commentaire);

        // Vérifier si toutes les étapes sont approuvées
        if (approbationService.estApprouve("DA", idDA)) {
            da.setStatut(DemandeAchatV2.Statut.APPROUVEE);
            
            // Réserver le budget
            if (da.getIdCentreCout() != null && da.getMontantEstime() != null) {
                budgetPort.reserverBudget(
                        da.getIdCentreCout(), 
                        java.time.Year.now().getValue(), 
                        da.getMontantEstime()
                );
            }
        }

        return daRepo.save(da);
    }

    @Transactional
    public DemandeAchatV2 rejeter(Long idDA, Long approverId, String motif) {
        DemandeAchatV2 da = daRepo.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        if (motif == null || motif.trim().isEmpty()) {
            throw new IllegalArgumentException("Un motif est obligatoire pour un rejet");
        }

        // Vérifier que l'approbateur n'est pas le créateur
        if (da.getIdDemandeur() != null && da.getIdDemandeur().equals(approverId)) {
            throw new IllegalStateException("Le créateur ne peut pas rejeter sa propre demande");
        }

        // Récupérer l'étape courante
        var etapeCourante = approbationService.getEtapeCourante("DA", idDA);
        if (etapeCourante == null) {
            throw new IllegalStateException("Aucune étape d'approbation en attente");
        }

        // Rejeter l'étape
        approbationService.rejeter(etapeCourante.getId(), approverId, motif);

        da.setStatut(DemandeAchatV2.Statut.REJETEE);

        return daRepo.save(da);
    }

    @Transactional
    public DemandeAchatV2 annuler(Long idDA) {
        DemandeAchatV2 da = daRepo.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        if (da.getStatut() == DemandeAchatV2.Statut.COMMANDEE) {
            throw new IllegalStateException("Une demande commandée ne peut plus être annulée");
        }

        da.setStatut(DemandeAchatV2.Statut.ANNULEE);
        approbationService.reinitialiserWorkflow("DA", idDA);

        return daRepo.save(da);
    }

    @Transactional
    public DemandeAchatV2 dispatchStock(Long idDA) {
        DemandeAchatV2 da = daRepo.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        if (da.getStatut() != DemandeAchatV2.Statut.APPROUVEE) {
            throw new IllegalStateException("Seule une demande approuvée peut être dispatchée");
        }

        // TODO: Appeler StockQueryPort pour vérifier la disponibilité
        // Pour l'instant, stub
        boolean stockDisponible = true; // Stub

        if (stockDisponible) {
            da.setStatut(DemandeAchatV2.Statut.SERVIE_PAR_STOCK);
            // Libérer la réservation budgétaire
            if (da.getIdCentreCout() != null && da.getMontantEstime() != null) {
                budgetPort.libererReservation(
                        da.getIdCentreCout(), 
                        java.time.Year.now().getValue(), 
                        da.getMontantEstime()
                );
            }
        } else {
            da.setStatut(DemandeAchatV2.Statut.EN_CONSULTATION);
        }

        return daRepo.save(da);
    }

    public DemandeAchatV2 findById(Long id) {
        return daRepo.findById(id).orElse(null);
    }

    public List<DemandeAchatV2> findAll() {
        return daRepo.findAll();
    }

    public List<DemandeAchatV2> findSoumisesEnAttente() {
        return daRepo.findSoumisesEnAttente();
    }

    public List<DemandeAchatV2> findByIdDemandeur(Long idDemandeur) {
        return daRepo.findByIdDemandeur(idDemandeur);
    }
}
