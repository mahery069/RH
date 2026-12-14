package mg.itu.rh.dashboard.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.model.StatutBonCommande;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.finance.model.StatutFacture;
import mg.itu.rh.finance.repository.FactureRepository;
import mg.itu.rh.stock.repository.ArticleRepository;
import mg.itu.rh.dashboard.dto.AchatVenteStockKpi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AchatVenteStockKpiService {

    private final DemandeAchatRepository demandeAchatRepository;
    private final BonCommandeRepository bonCommandeRepository;
    private final FactureRepository factureRepository;
    private final ArticleRepository articleRepository;

    public AchatVenteStockKpi calculerKpi() {
        return new AchatVenteStockKpi(
            demandesParStatut(),
            delaiMoyenValidationJours(),
            pourcentageServiesParStock(),
            economieRealisee(),
            nombreMoyenOffresParConsultation(),
            tauxLivraisonConforme(),
            ralEnCours(),
            retardsLivraison(),
            reclamations(),
            facturesBloquees(),
            montantAPayerCetteSemaine(),
            retardsPaiement(),
            encaissementsAttendus(),
            tresoreriePrevisionnelle(),
            valeurStockDisponible(),
            rupturesStock(),
            valeurStockQuarantaine(),
            ecartsInventaire(),
            caVentes(),
            budgetParCentre()
        );
    }

    // M1 - Demandes d'achat
    private Map<String, Long> demandesParStatut() {
        try {
            Map<String, Long> result = new LinkedHashMap<>();
            List<StatutDemandeAchat> statuts = List.of(
                StatutDemandeAchat.BROUILLON,
                StatutDemandeAchat.SOUMISE,
                StatutDemandeAchat.VALIDEE_CHEF,
                StatutDemandeAchat.VALIDEE_ACHAT,
                StatutDemandeAchat.VALIDEE_FINANCE,
                StatutDemandeAchat.VALIDEE_DG,
                StatutDemandeAchat.REJETEE,
                StatutDemandeAchat.CONVERTIE_EN_BC
            );
            for (StatutDemandeAchat statut : statuts) {
                result.put(statut.name(), demandeAchatRepository.countByStatut(statut));
            }
            return result;
        } catch (Exception e) {
            Map<String, Long> result = new LinkedHashMap<>();
            List<StatutDemandeAchat> statuts = List.of(
                StatutDemandeAchat.BROUILLON,
                StatutDemandeAchat.SOUMISE,
                StatutDemandeAchat.VALIDEE_CHEF,
                StatutDemandeAchat.VALIDEE_ACHAT,
                StatutDemandeAchat.VALIDEE_FINANCE,
                StatutDemandeAchat.VALIDEE_DG,
                StatutDemandeAchat.REJETEE,
                StatutDemandeAchat.CONVERTIE_EN_BC
            );
            for (StatutDemandeAchat statut : statuts) {
                result.put(statut.name(), 0L);
            }
            return result;
        }
    }

    private Double delaiMoyenValidationJours() {
        // Simplifié pour l'instant - nécessitera les données de validation
        List<mg.itu.rh.achat.model.DemandeAchat> demandes = 
            demandeAchatRepository.findByStatutIn(List.of(
                StatutDemandeAchat.VALIDEE_DG,
                StatutDemandeAchat.CONVERTIE_EN_BC,
                StatutDemandeAchat.REJETEE
            ));
        
        if (demandes.isEmpty()) {
            return 0.0;
        }
        
        // Calcul basé sur dateSoumission et dateValidationFinale
        double moyenne = demandes.stream()
            .filter(d -> d.getDateSoumission() != null && d.getDateValidationFinale() != null)
            .mapToLong(d -> ChronoUnit.DAYS.between(d.getDateSoumission(), d.getDateValidationFinale()))
            .average()
            .orElse(0.0);
        
        return Math.round(moyenne * 10.0) / 10.0;
    }

    private Double pourcentageServiesParStock() {
        // Simplifié - nécessitera le tracking des lignes dispatchées du stock
        long totalDemandes = demandeAchatRepository.count();
        if (totalDemandes == 0) return 0.0;
        
        // Pour l'instant, valeur placeholder
        return 0.0;
    }

    // M2 - Consultation/BC
    private BigDecimal economieRealisee() {
        // Nécessitera le tracking des prix proforma vs prix BC
        return BigDecimal.ZERO;
    }

    private Double nombreMoyenOffresParConsultation() {
        // Nécessitera les données de consultation fournisseurs
        return 0.0;
    }

    // M3 - Réception
    private Double tauxLivraisonConforme() {
        // Nécessitera les données de réception
        return 0.0;
    }

    private long ralEnCours() {
        // RAL = Reste à livrer - BC partiellement livrés
        return bonCommandeRepository.findByStatut(StatutBonCommande.PARTIELLEMENT_LIVRE).size();
    }

    private long retardsLivraison() {
        LocalDate aujourdHui = LocalDate.now();
        // Nécessitera les données de dateLivraisonPrevie
        return 0L;
    }

    private long reclamations() {
        // Nécessitera les données de réclamations
        return 0L;
    }

    // M4 - Facturation
    private long facturesBloquees() {
        try {
            return factureRepository.findByStatut(StatutFacture.BLOQUEE).size();
        } catch (Exception e) {
            return 0L;
        }
    }

    private BigDecimal montantAPayerCetteSemaine() {
        try {
            LocalDate debutSemaine = LocalDate.now();
            LocalDate finSemaine = debutSemaine.plusDays(7);
            
            BigDecimal montant = factureRepository.sumMontantRestantByStatutIn(
                List.of(StatutFacture.VALIDEE, StatutFacture.PARTIELLEMENT_PAYEE)
            );
            
            return montant != null ? montant : BigDecimal.ZERO;
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private long retardsPaiement() {
        try {
            LocalDate aujourdHui = LocalDate.now();
            // Factures avec dateEcheance < aujourdHui et statut != PAYEE
            return factureRepository.findByDateEcheanceBetween(
                LocalDate.of(2000, 1, 1), aujourdHui.minusDays(1)
            ).stream()
                .filter(f -> f.getStatut() != StatutFacture.PAYEE)
                .count();
        } catch (Exception e) {
            return 0L;
        }
    }

    private BigDecimal encaissementsAttendus() {
        // Pour les ventes - nécessitera les données de factures clients
        return BigDecimal.ZERO;
    }

    private BigDecimal tresoreriePrevisionnelle() {
        // Trésorerie = encaissements - décaissements
        return encaissementsAttendus().subtract(montantAPayerCetteSemaine());
    }

    // M5 - Stock/Ventes
    private BigDecimal valeurStockDisponible() {
        try {
            BigDecimal valeur = articleRepository.sumValeurStockDisponible();
            return valeur != null ? valeur : BigDecimal.ZERO;
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private long rupturesStock() {
        try {
            return articleRepository.findIdsArticlesEnRupture().size();
        } catch (Exception e) {
            return 0L;
        }
    }

    private BigDecimal valeurStockQuarantaine() {
        try {
            BigDecimal valeur = articleRepository.sumValeurStockQuarantaine();
            return valeur != null ? valeur : BigDecimal.ZERO;
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private long ecartsInventaire() {
        // Nécessitera les données d'inventaire
        return 0L;
    }

    private BigDecimal caVentes() {
        // Nécessitera les données de ventes
        return BigDecimal.ZERO;
    }

    // Transversal - Budget
    private Map<String, AchatVenteStockKpi.BudgetParCentre> budgetParCentre() {
        // Nécessitera les données de budget par centre de coût
        return new LinkedHashMap<>();
    }
}
