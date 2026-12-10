package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.*;
import mg.itu.rh.achat.repository.*;
import mg.itu.rh.besoin.model.Departement;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.besoin.repository.DepartementRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class DemoWorkflowService {

    private final DemandeAchatService daService;
    private final BonCommandeService bcService;
    private final BonReceptionService brService;
    private final FactureService factureService;
    private final ReceptionStockService receptionStockService;
    
    private final DemandeAchatRepository daRepo;
    private final BonCommandeRepository bcRepo;
    private final BonReceptionRepository brRepo;
    private final FactureRepository factureRepo;
    
    private final EmployeRepository employeRepo;
    private final DepartementRepository departementRepo;
    private final FournisseurRepository fournisseurRepo;

    @Transactional
    public Map<String, Object> executerScenarioComplet() {
        Map<String, Object> resultat = new HashMap<>();
        
        try {
            // Étape 1 : Créer une Demande d'Achat
            log.info("=== Étape 1 : Création Demande d'Achat ===");
            DemandeAchat da = creerDemandeAchatDemo();
            resultat.put("demandeAchat", da.getReference());
            log.info("DA créée : {}", da.getReference());

            // Étape 2 : Soumettre la DA
            log.info("=== Étape 2 : Soumission ===");
            daService.soumettrePourValidation(da.getId());
            log.info("DA soumise");

            // Étape 3 : Validation par le Chef
            log.info("=== Étape 3 : Validation Chef ===");
            daService.validerEtape(da.getId(), mg.itu.rh.achat.model.StatutDemandeAchat.VALIDEE_CHEF);
            log.info("DA validée par Chef");

            // Étape 4 : Validation par Achat
            log.info("=== Étape 4 : Validation Achat ===");
            daService.validerEtape(da.getId(), mg.itu.rh.achat.model.StatutDemandeAchat.VALIDEE_ACHAT);
            log.info("DA validée par Achat");

            // Étape 5 : Validation par Finance
            log.info("=== Étape 5 : Validation Finance ===");
            daService.validerEtape(da.getId(), mg.itu.rh.achat.model.StatutDemandeAchat.VALIDEE_FINANCE);
            log.info("DA validée par Finance");

            // Étape 6 : Validation par DG
            log.info("=== Étape 6 : Validation DG ===");
            daService.validerEtape(da.getId(), mg.itu.rh.achat.model.StatutDemandeAchat.VALIDEE_DG);
            log.info("DA validée par DG");

            // Étape 7 : Créer Bon de Commande
            log.info("=== Étape 7 : Création Bon de Commande ===");
            Fournisseur fournisseur = getFournisseurDemo();
            BonCommande bc = bcService.creerDepuisDemande(da.getId(), fournisseur.getId());
            resultat.put("bonCommande", bc.getReference());
            log.info("BC créé : {}", bc.getReference());

            // Étape 8 : Envoyer le BC au fournisseur
            log.info("=== Étape 8 : Envoi BC ===");
            bcService.envoyer(bc.getId());
            log.info("BC envoyé");

            // Étape 9 : Accepter le BC
            log.info("=== Étape 9 : Acceptation BC ===");
            bcService.accepter(bc.getId());
            log.info("BC accepté");

            // Étape 10 : Créer Bon de Réception
            log.info("=== Étape 10 : Création Bon de Réception ===");
            BonReception br = brService.creerDepuisBC(bc.getId(), "Réception conforme");
            resultat.put("bonReception", br.getReference());
            log.info("BR créé : {}", br.getReference());

            // Étape 11 : Valider la réception
            log.info("=== Étape 11 : Validation Réception ===");
            brService.valider(br.getId());
            log.info("BR validé");

            // Étape 12 : Mettre à jour le stock
            log.info("=== Étape 12 : Mise à jour Stock ===");
            receptionStockService.mettreAJourStockDepuisBR(br.getId());
            log.info("Stock mis à jour");

            // Étape 13 : Créer Facture
            log.info("=== Étape 13 : Création Facture ===");
            Facture facture = factureService.creerDepuisBR(br.getId(), LocalDate.now(), "FAC-2024-001");
            resultat.put("facture", facture.getReference());
            log.info("Facture créée : {}", facture.getReference());

            // Étape 14 : Valider la facture
            log.info("=== Étape 14 : Validation Facture ===");
            factureService.valider(facture.getId());
            log.info("Facture validée");

            // Étape 15 : Marquer la facture payée
            log.info("=== Étape 15 : Paiement Facture ===");
            factureService.marquerPayee(facture.getId(), LocalDate.now());
            log.info("Facture payée");

            resultat.put("statut", "SUCCES");
            resultat.put("message", "Scénario exécuté avec succès");
            
            log.info("=== Scénario terminé avec succès ===");
            
        } catch (Exception e) {
            log.error("Erreur lors du scénario", e);
            resultat.put("statut", "ERREUR");
            resultat.put("message", e.getMessage());
        }
        
        return resultat;
    }

    private DemandeAchat creerDemandeAchatDemo() {
        Employe demandeur = getEmployeDemo();
        Departement departement = getDepartementDemo();
        
        DemandeAchat da = new DemandeAchat();
        da.setReference("DA-DEMO");
        da.setStatut(StatutDemandeAchat.BROUILLON);
        da.setDemandeur(demandeur);
        da.setDepartement(departement);
        da.setDateBesoin(LocalDate.now());
        da.setMotif("Besoin de matériel informatique pour le service");
        
        LigneDemandeAchat ligne = new LigneDemandeAchat();
        ligne.setDesignation("Ordinateur portable");
        ligne.setQuantite(2);
        ligne.setPrixUnitaireEstime(new BigDecimal("1500000"));
        ligne.setUnite("Unité");
        
        da.addLigne(ligne);
        
        return daRepo.save(da);
    }

    private Employe getEmployeDemo() {
        return employeRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Aucun employé disponible pour la démo"));
    }

    private Departement getDepartementDemo() {
        return departementRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Aucun département disponible pour la démo"));
    }

    private Fournisseur getFournisseurDemo() {
        return fournisseurRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Aucun fournisseur disponible pour la démo"));
    }
}
