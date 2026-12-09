package mg.itu.rh.socle.config;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Cree les utilisateurs de test au demarrage (mot de passe : Passw0rd!).
 * L'ordre donne les ids 1 a 6 : rh, manager, finance, direction, admin, manager2.
 * A SUPPRIMER ou desactiver en production.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "rh.donnees-initiales", name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class DonneesInitiales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DonneesInitiales.class);
    private static final String MOT_DE_PASSE_TEST = "Passw0rd!";

    private final UtilisateurRepository utilisateurRepo;
    private final RoleRepository roleRepo;
    private final EmployeRepository employeRepo;
    private final PasswordEncoder encoder;
    private final DemandeRecrutementRepository demandeRepo;
    private final OffreRecrutementRepository offreRepo;

    @Override
    @Transactional
    public void run(String... args) {
        creer("rh", "RH");
        creer("manager", "MANAGER");
        creer("finance", "FINANCE");
        creer("direction", "DIRECTION");
        creer("admin", "ADMIN");
        creer("manager2", "MANAGER");
        // Module 3 AVS - Rôles Achat-Vente-Stock
        creer("acheteur", "ACHETEUR");
        creer("magasinier", "MAGASINIER");
        creer("chefmagasin", "CHEF_MAGASIN");
        creer("respachats", "RESPONSABLE_ACHATS");
        creer("chefcptable", "CHEF_COMPTABLE");
        creer("comptable", "COMPTABLE");
        creer("qualite", "QUALITE");
        creerCompteEmployeTest();
        creerOffreTest();
    }

    private void creer(String login, String codeRole) {
        if (utilisateurRepo.existsByLogin(login)) {
            return;
        }
        // Créer le rôle s'il n'existe pas (pour les tests sans migrations)
        var role = roleRepo.findByCode(codeRole).orElseGet(() -> {
            var newRole = new mg.itu.rh.socle.model.Role();
            newRole.setCode(codeRole);
            newRole.setLibelle(codeRole.replace("_", " "));
            return roleRepo.save(newRole);
        });
        Utilisateur u = new Utilisateur();
        u.setLogin(login);
        u.setMotDePasseHash(encoder.encode(MOT_DE_PASSE_TEST));
        u.setRole(role);
        u.setActif(true);
        utilisateurRepo.save(u);
        log.info("Utilisateur de test cree : {} ({})", login, codeRole);
    }

    private void creerCompteEmployeTest() {
        Employe employe = employeRepo.findByStatut(StatutEmploye.ACTIF).stream()
                .sorted(java.util.Comparator.comparing(Employe::getId))
                .findFirst()
                .orElse(null);
        if (employe == null) {
            employe = creerEmployeTest();
        }

        Utilisateur compte = utilisateurRepo.findByLogin("employe").orElseGet(Utilisateur::new);
        compte.setLogin("employe");
        compte.setMotDePasseHash(encoder.encode(MOT_DE_PASSE_TEST));
        compte.setRole(roleRepo.findByCode("EMPLOYE").orElseThrow());
        compte.setActif(true);
        compte.setIdEmploye(employe.getId());
        utilisateurRepo.save(compte);
        log.info("Compte de test employe pret : employe (matricule {})", employe.getMatricule());
    }

    private Employe creerEmployeTest() {
        Employe employe = employeRepo.findByMatricule("EMP-TEST-001").orElseGet(Employe::new);
        employe.setMatricule("EMP-TEST-001");
        employe.setNom("Employe");
        employe.setPrenom("Test");
        employe.setEmail("employe.test@localhost");
        employe.setDateEmbauche(LocalDate.now());
        employe.setStatut(StatutEmploye.ACTIF);
        Employe saved = employeRepo.save(employe);
        log.info("Salarie de test cree : {} {}", saved.getPrenom(), saved.getNom());
        return saved;
    }

    private void creerOffreTest() {
        if (offreRepo.existsByReference("OFF-2026-0001")) {
            return;
        }

        DemandeRecrutement demande = demandeRepo.findAll().stream()
                .filter(d -> d.getStatut() == StatutDemande.LANCEE)
                .findFirst()
                .orElse(null);

        if (demande == null) {
            log.warn("Aucune demande LANCEE trouvee pour creer l'offre de test");
            return;
        }

        OffreRecrutement offre = new OffreRecrutement();
        offre.setDemande(demande);
        offre.setReference("OFF-2026-0001");
        offre.setIntitule("Développeur Java Full Stack");
        offre.setDescription("Nous recherchons un développeur Java expérimenté pour rejoindre notre équipe. Vous travaillerez sur des projets innovants en utilisant Spring Boot, React et PostgreSQL.");
        offre.setLieu("Antananarivo");
        offre.setStatut(StatutOffre.PUBLIEE);
        offre.setDatePublication(LocalDate.now().minusDays(7));
        offre.setDateCloture(LocalDate.now().plusDays(30));
        offre = offreRepo.save(offre);

        log.info("Offre de test creee : {} ({})", offre.getReference(), offre.getIntitule());
    }
}