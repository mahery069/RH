package mg.itu.rh.reception.config;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.LigneBonCommande;
import mg.itu.rh.achat.model.StatutBonCommande;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.achat.repository.LigneBonCommandeRepository;
import mg.itu.rh.besoin.model.Departement;
import mg.itu.rh.besoin.repository.DepartementRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.reception.model.BonLivraison;
import mg.itu.rh.reception.model.BonLivraisonLigne;
import mg.itu.rh.reception.model.StatutBonLivraison;
import mg.itu.rh.reception.repository.BonLivraisonLigneRepository;
import mg.itu.rh.reception.repository.BonLivraisonRepository;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.stock.model.Depot;
import mg.itu.rh.stock.repository.DepotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Seeds du Module 3 Réception : depots, fournisseurs, bons de commande, bons de livraison.
 * Idempotent : ne cree que ce qui manque.
 * Utilise le pattern Builder pour eviter les problemes de generation Lombok.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "rh.donnees-initiales", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReceptionDonneesInitiales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ReceptionDonneesInitiales.class);

    private final UtilisateurRepository utilisateurRepo;
    private final FournisseurRepository fournisseurRepo;
    private final DepotRepository depotRepo;
    private final BonCommandeRepository bonCommandeRepo;
    private final LigneBonCommandeRepository ligneBonCommandeRepo;
    private final BonLivraisonRepository bonLivraisonRepo;
    private final BonLivraisonLigneRepository bonLivraisonLigneRepo;
    private final DemandeAchatRepository demandeAchatRepo;
    private final EmployeRepository employeRepo;
    private final DepartementRepository departementRepo;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(String... args) {
        creerDepots();
        creerFournisseurs();
        creerEmployeEtDepartement();
        creerDemandeAchat();
        creerBonsCommandeEtLivraison();
    }

    /** Cree des depots de test. */
    private void creerDepots() {
        if (depotRepo.count() > 0) return;

        List<Depot> depots = List.of(
            new Depot("DEP01", "Magasin Principal", "MAGASIN"),
            new Depot("DEP02", "Magasin Production", "PRODUCTION"),
            new Depot("DEP03", "Zone Quarantaine", "QUARANTAINE"),
            new Depot("DEP04", "Depot Secondaire", "MAGASIN")
        );

        for (Depot d : depots) {
            if (depotRepo.findByCode(d.getCode()) == null) {
                d.setActif(true);
                depotRepo.save(d);
                log.info("Depot cree : {}", d.getCode());
            }
        }
    }

    /** Cree des fournisseurs de test. */
    private void creerFournisseurs() {
        if (fournisseurRepo.count() > 0) return;

        List<Fournisseur> fournisseurs = List.of(
            new Fournisseur("FOUR01", "Fournisseur Alpha SARL"),
            new Fournisseur("FOUR02", "Beta Industries"),
            new Fournisseur("FOUR03", "Gamma Distribution"),
            new Fournisseur("FOUR04", "Delta Services")
        );

        for (Fournisseur f : fournisseurs) {
            if (fournisseurRepo.findByCode(f.getCode()) == null) {
                f.setEmail(f.getCode().toLowerCase() + "@exemple.com");
                f.setTelephone("034 " + f.getCode().substring(4) + " 00 00");
                f.setEstActif(true);
                f.setNoteQualite(80);
                fournisseurRepo.save(f);
                log.info("Fournisseur cree : {}", f.getCode());
            }
        }
    }

    /** Cree un employe et un departement de test pour la DemandeAchat. */
    private void creerEmployeEtDepartement() {
        // Employe
        if (employeRepo.findByMatricule("EMP-TEST-001").isEmpty()) {
            Employe employe = new Employe();
            employe.setMatricule("EMP-TEST-001");
            employe.setNom("Test");
            employe.setPrenom("Demandeur");
            employe.setEmail("test@exemple.com");
            employe.setStatut(StatutEmploye.ACTIF);
            employe.setDateEmbauche(LocalDate.of(2020, 1, 1));
            employeRepo.save(employe);
            log.info("Employe test cree : {}", employe.getMatricule());
        }

        // Departement
        if (departementRepo.findByCode("DEP-TEST") == null) {
            Departement departement = new Departement();
            departement.setCode("DEP-TEST");
            departement.setNom("Departement Test");
            departement.setActif(true);
            departementRepo.save(departement);
            log.info("Departement test cree : {}", departement.getCode());
        }
    }

    /** Cree une DemandeAchat de test. */
    private void creerDemandeAchat() {
        if (demandeAchatRepo.count() > 0) return;

        Optional<Employe> employeOpt = employeRepo.findByMatricule("EMP-TEST-001");
        Departement departement = departementRepo.findByCode("DEP-TEST");

        if (employeOpt.isEmpty() || departement == null) {
            log.warn("Employe ou Departement manquant, impossible de creer DemandeAchat");
            return;
        }

        DemandeAchat da = new DemandeAchat(
            "DA-2024-001",
            StatutDemandeAchat.CONVERTIE_EN_BC,
            employeOpt.get(),
            departement,
            LocalDate.of(2024, 1, 10),
            "Demande de test pour Module 3",
            false
        );
        da.setDateSoumission(LocalDate.of(2024, 1, 12));
        da.setDateValidationFinale(LocalDate.of(2024, 1, 14));
        demandeAchatRepo.save(da);
        log.info("DemandeAchat test cree : {}", da.getReference());
    }

    /** Cree des bons de commande et bons de livraison lies. */
    private void creerBonsCommandeEtLivraison() {
        if (bonCommandeRepo.count() > 0 && bonLivraisonRepo.count() > 0) return;

        Utilisateur magasinier = utilisateurRepo.findByLogin("magasinier").orElse(null);

        Fournisseur four01 = fournisseurRepo.findByCode("FOUR01");
        Fournisseur four02 = fournisseurRepo.findByCode("FOUR02");

        Optional<DemandeAchat> daOpt = demandeAchatRepo.findByReference("DA-2024-001");
        if (daOpt.isEmpty()) {
            log.warn("DemandeAchat DA-2024-001 non trouvee, annulation creation BC");
            return;
        }
        DemandeAchat da = daOpt.get();

        if (four01 == null || four02 == null) {
            log.warn("Fournisseurs non trouves, annulation creation BL");
            return;
        }

        // BC 1 - FOUR01
        BonCommande bc1 = new BonCommande("BC-2024-001", StatutBonCommande.ACCEPTE, da, four01, LocalDate.of(2024, 1, 15));
        bonCommandeRepo.save(bc1);

        LigneBonCommande bc1l1 = new LigneBonCommande("Ramette papier A4", 100, new BigDecimal("25000"));
        bc1l1.setBonCommande(bc1);
        ligneBonCommandeRepo.save(bc1l1);

        LigneBonCommande bc1l2 = new LigneBonCommande("Clavier USB", 20, new BigDecimal("45000"));
        bc1l2.setBonCommande(bc1);
        ligneBonCommandeRepo.save(bc1l2);

        LigneBonCommande bc1l3 = new LigneBonCommande("Écran 24 pouces", 10, new BigDecimal("650000"));
        bc1l3.setBonCommande(bc1);
        ligneBonCommandeRepo.save(bc1l3);

        // BC 2 - FOUR02 (matiere premiere)
        BonCommande bc2 = new BonCommande("BC-2024-002", StatutBonCommande.ACCEPTE, da, four02, LocalDate.of(2024, 2, 1));
        bonCommandeRepo.save(bc2);

        LigneBonCommande bc2l1 = new LigneBonCommande("Farine T55", 500, new BigDecimal("3500"));
        bc2l1.setBonCommande(bc2);
        ligneBonCommandeRepo.save(bc2l1);

        LigneBonCommande bc2l2 = new LigneBonCommande("Sucre blanc", 100, new BigDecimal("4500"));
        bc2l2.setBonCommande(bc2);
        ligneBonCommandeRepo.save(bc2l2);

        // BL 1 pour BC-2024-001 (livraison partielle)
        BonLivraison bl1 = BonLivraison.builder()
            .numeroBlFournisseur("BL-FOUR01-2024-001")
            .idBc(bc1.getId())
            .idFournisseur(four01.getId())
            .dateLivraison(LocalDate.of(2024, 1, 25))
            .livreurNom("Jean Rakoto")
            .statut(StatutBonLivraison.SAISI)
            .createdBy(magasinier != null ? magasinier.getId() : null)
            .build();
        bonLivraisonRepo.save(bl1);

        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl1.getId()).idBcLigne(bc1l1.getId()).qteLivree(new BigDecimal("80")).build());
        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl1.getId()).idBcLigne(bc1l2.getId()).qteLivree(new BigDecimal("20")).build());
        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl1.getId()).idBcLigne(bc1l3.getId()).qteLivree(new BigDecimal("5")).build());

        // BL 2 pour BC-2024-001 (reste)
        BonLivraison bl2 = BonLivraison.builder()
            .numeroBlFournisseur("BL-FOUR01-2024-002")
            .idBc(bc1.getId())
            .idFournisseur(four01.getId())
            .dateLivraison(LocalDate.of(2024, 2, 5))
            .livreurNom("Paul Raso")
            .statut(StatutBonLivraison.SAISI)
            .createdBy(magasinier != null ? magasinier.getId() : null)
            .build();
        bonLivraisonRepo.save(bl2);

        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl2.getId()).idBcLigne(bc1l1.getId()).qteLivree(new BigDecimal("20")).build());
        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl2.getId()).idBcLigne(bc1l3.getId()).qteLivree(new BigDecimal("5")).build());

        // BL 3 pour BC-2024-002 (matiere premiere - livraison complete)
        BonLivraison bl3 = BonLivraison.builder()
            .numeroBlFournisseur("BL-FOUR02-2024-001")
            .idBc(bc2.getId())
            .idFournisseur(four02.getId())
            .dateLivraison(LocalDate.of(2024, 2, 15))
            .livreurNom("Marie Andry")
            .statut(StatutBonLivraison.SAISI)
            .createdBy(magasinier != null ? magasinier.getId() : null)
            .build();
        bonLivraisonRepo.save(bl3);

        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl3.getId()).idBcLigne(bc2l1.getId()).qteLivree(new BigDecimal("500")).build());
        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl3.getId()).idBcLigne(bc2l2.getId()).qteLivree(new BigDecimal("100")).build());

        // BL 4 pour BC-2024-002 (surplus - livraison supplementaire)
        BonLivraison bl4 = BonLivraison.builder()
            .numeroBlFournisseur("BL-FOUR02-2024-002")
            .idBc(bc2.getId())
            .idFournisseur(four02.getId())
            .dateLivraison(LocalDate.of(2024, 2, 20))
            .livreurNom("Marie Andry")
            .statut(StatutBonLivraison.SAISI)
            .createdBy(magasinier != null ? magasinier.getId() : null)
            .build();
        bonLivraisonRepo.save(bl4);

        bonLivraisonLigneRepo.save(BonLivraisonLigne.builder()
            .idBl(bl4.getId()).idBcLigne(bc2l1.getId()).qteLivree(new BigDecimal("50")).build());

        log.info("Donnees de test Module 3 Reception initialisees : 2 BC, 4 BL avec lignes");
    }
}