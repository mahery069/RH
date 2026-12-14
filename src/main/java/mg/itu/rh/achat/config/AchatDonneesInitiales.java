package mg.itu.rh.achat.config;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.model.ParametreSysteme;
import mg.itu.rh.socle.model.RegleApprobation;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.TypeValeur;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.ParametreSystemeRepository;
import mg.itu.rh.socle.repository.RegleApprobationRepository;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Seeds du module 1 (equivalent de la migration V1000, le projet tourne en ddl-auto=update sans Flyway) :
 * nouveaux roles, comptes de test (mot de passe Passw0rd!), parametres achats, regles d'approbation DA, articles de demo.
 * Idempotent : ne cree que ce qui manque.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "rh.donnees-initiales", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AchatDonneesInitiales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AchatDonneesInitiales.class);

    private final RoleRepository roleRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final ParametreSystemeRepository parametreRepo;
    private final RegleApprobationRepository regleRepo;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void run(String... args) {
        corrigerSchema();

        role("ACHETEUR", "Acheteur");
        role("MAGASINIER", "Magasinier");
        role("PRODUCTION", "Production");
        role("CHEF_COMPTABLE", "Chef comptable");
        role("DIRECTEUR_FINANCIER", "Directeur financier");
        role("DIRECTION_GENERALE", "Direction générale");
        role("COMMERCIAL", "Commercial");
        role("CAISSIER", "Caissier");

        utilisateur("acheteur", "ACHETEUR");
        utilisateur("magasinier", "MAGASINIER");
        utilisateur("production", "PRODUCTION");
        utilisateur("chefcompta", "CHEF_COMPTABLE");
        utilisateur("daf", "DIRECTEUR_FINANCIER");
        utilisateur("dg", "DIRECTION_GENERALE");
        utilisateur("commercial", "COMMERCIAL");
        utilisateur("caissier", "CAISSIER");

        parametre("SEUIL_N1", "100000", TypeValeur.DECIMAL, "Achats : seuil du 1er niveau d'approbation (Ar)");
        parametre("SEUIL_N2", "1000000", TypeValeur.DECIMAL, "Achats : seuil du 2e niveau d'approbation (Ar)");
        parametre("SEUIL_N3", "5000000", TypeValeur.DECIMAL, "Achats : seuil du 3e niveau d'approbation (Ar)");
        parametre("APPROBATION_CUMULATIVE", "true", TypeValeur.TEXT, "Achats : les niveaux d'approbation se cumulent");
        parametre("JETON_EMAIL_DUREE_H", "48", TypeValeur.INTEGER, "Achats : validité des liens d'approbation par e-mail (h)");
        parametre("TVA_TAUX_DEFAUT", "20", TypeValeur.DECIMAL, "Taux de TVA par défaut (%)");
        parametre("DELEGATION_SI_ABSENT", "true", TypeValeur.TEXT, "Achats : délégation au supérieur si l'approbateur est absent");

        // Regles DA cumulatives : <= 100 000 -> 1 niveau ; <= 1 M -> 2 niveaux ; au-dela -> 3 niveaux
        if (regleRepo.findByTypeDocumentOrderByNiveau("DA").isEmpty()) {
            regle("DA", 1, "0", null, "MANAGER");                       // chef hierarchique du demandeur
            regle("DA", 2, "100000.01", null, "DIRECTEUR_FINANCIER");   // au-dela de SEUIL_N1
            regle("DA", 3, "1000000.01", null, "DIRECTION_GENERALE");   // au-dela de SEUIL_N2
            log.info("Regles d'approbation DA initialisees");
        }

        article("ART-PAP-A4", "Ramette papier A4", "ramette", false, "25000", 6);
        article("ART-CLA-USB", "Clavier USB", "unité", false, "45000", 0);
        article("ART-ECR-24", "Écran 24 pouces", "unité", false, "650000", 2);
        article("MP-FAR-T55", "Farine T55", "kg", true, "3500", 500);
        article("MP-SUC-001", "Sucre blanc", "kg", true, "4500", 50);
    }

    /** L'ancienne table cible des lignes (demande_achat) a laisse une FK parasite qui bloque les insertions. */
    private void corrigerSchema() {
        try {
            jdbc.execute("""
                    DO $$ DECLARE r record; BEGIN
                      FOR r IN SELECT con.conname FROM pg_constraint con
                               JOIN pg_class t ON t.oid = con.conrelid
                               JOIN pg_class f ON f.oid = con.confrelid
                               WHERE t.relname = 'demande_achat_ligne' AND f.relname = 'demande_achat' AND con.contype = 'f'
                      LOOP EXECUTE 'ALTER TABLE demande_achat_ligne DROP CONSTRAINT ' || quote_ident(r.conname); END LOOP;
                    END $$""");
        } catch (RuntimeException e) {
            log.debug("Correction du schema ignoree : {}", e.getMessage());
        }
    }

    private void role(String code, String libelle) {
        if (roleRepo.findByCode(code).isEmpty()) {
            Role r = new Role();
            r.setCode(code);
            r.setLibelle(libelle);
            roleRepo.save(r);
        }
    }

    private void utilisateur(String login, String role) {
        if (utilisateurRepo.existsByLogin(login)) return;
        Utilisateur u = new Utilisateur();
        u.setLogin(login);
        u.setMotDePasseHash(encoder.encode("Passw0rd!"));
        u.setRole(roleRepo.findByCode(role).orElseThrow());
        u.setActif(true);
        utilisateurRepo.save(u);
        log.info("Utilisateur achats cree : {} ({})", login, role);
    }

    private void parametre(String code, String valeur, TypeValeur type, String description) {
        if (parametreRepo.findByCode(code).isPresent()) return;
        ParametreSysteme p = new ParametreSysteme();
        p.setCode(code);
        p.setValeur(valeur);
        p.setTypeValeur(type);
        p.setDescription(description);
        parametreRepo.save(p);
    }

    private void regle(String type, int niveau, String min, String max, String role) {
        RegleApprobation r = new RegleApprobation();
        r.setTypeDocument(type);
        r.setNiveau(niveau);
        r.setMontantMin(min == null ? null : new BigDecimal(min));
        r.setMontantMax(max == null ? null : new BigDecimal(max));
        r.setRoleRequis(role);
        r.setCumulatif(true);
        regleRepo.save(r);
    }

    private void article(String code, String designation, String unite, boolean mp, String prix, int stock) {
        Long articleId = jdbc.query("""
                SELECT id FROM article WHERE code = ?
                """, (rs, row) -> rs.getLong(1), code).stream().findFirst().orElse(null);
        if (articleId == null) {
            articleId = jdbc.queryForObject("""
                    INSERT INTO article (code, libelle, type, unite, stock_min, prix_vente, taux_tva, actif, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 0, ?, 0, true, now(), now()) RETURNING id
                    """, Long.class, code, designation, mp ? "MATIERE_PREMIERE" : "FOURNITURE",
                    unite, new BigDecimal(prix));
        }

        Long depotId = depotPrincipalId();
        Long utilisateurId = jdbc.queryForObject("""
                SELECT id FROM utilisateur WHERE login = 'magasinier'
                """, Long.class);
        Integer mouvementsExistants = jdbc.queryForObject("""
                SELECT count(*) FROM mouvement_stock WHERE id_article = ?
                """, Integer.class, articleId);
        if (stock > 0 && mouvementsExistants != null && mouvementsExistants == 0) {
            jdbc.update("""
                    INSERT INTO mouvement_stock
                        (id_article, id_depot, sens, type, quantite, cout_unitaire,
                         document_type, document_id, id_utilisateur, date_mouvement)
                    VALUES (?, ?, 'ENTREE', 'AJUSTEMENT', ?, ?, 'INITIALISATION', ?, ?, now())
                    """, articleId, depotId, BigDecimal.valueOf(stock), new BigDecimal(prix),
                    articleId, utilisateurId);
            jdbc.update("""
                    INSERT INTO stock_valorisation (id_article, cump)
                    VALUES (?, ?) ON CONFLICT (id_article) DO NOTHING
                    """, articleId, new BigDecimal(prix));
        }
    }

    private Long depotPrincipalId() {
        jdbc.update("""
                INSERT INTO depot (code, libelle, type, actif, created_at, updated_at)
                VALUES ('DEP01', 'Magasin Principal', 'MAGASIN', true, now(), now())
                ON CONFLICT (code) DO NOTHING
                """);
        return jdbc.queryForObject("SELECT id FROM depot WHERE code = 'DEP01'", Long.class);
    }
}
