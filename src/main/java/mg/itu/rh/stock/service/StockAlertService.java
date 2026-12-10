package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.stock.port.DemandeAchatPort;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockAlertService {

    private final JdbcTemplate jdbc;
    private final ParametreService parametres;
    private final ObjectProvider<DemandeAchatPort> demandeAchat;
    private final NotificationService notifications;
    private final EmailService emails;

    @Transactional(readOnly = true)
    public List<AlerteStock> alertes() {
        int jours = parametres.getInt("JOURS_CONSOMMATION_MOYENNE", 30);
        if (jours <= 0) throw new IllegalStateException("JOURS_CONSOMMATION_MOYENNE doit être supérieur à zéro");
        return lireAlertes(jours);
    }

    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public void creerDemandesAutomatiques() {
        if (!demandeAutomatiqueActive()) return;
        List<AlerteStock> actives = lireAlertes(parametres.getInt("JOURS_CONSOMMATION_MOYENNE", 30));
        if (actives.isEmpty()) return;
        DemandeAchatPort port = demandeAchat.getIfAvailable();
        if (port == null) {
            log.warn("DA_AUTO_ACTIVE est actif mais le port de création de DA du module M1 n'est pas disponible");
            return;
        }
        for (AlerteStock alerte : actives) {
            if (!alerte.sousSeuil()) continue;
            boolean dejaCreee = Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS(SELECT 1 FROM stock_reapprovisionnement
                                  WHERE id_article = ? AND date_alerte = CURRENT_DATE)
                    """, Boolean.class, alerte.articleId()));
            if (dejaCreee) continue;
            BigDecimal cible = alerte.stockMax() != null && alerte.stockMax().compareTo(alerte.stockMin()) > 0
                    ? alerte.stockMax() : alerte.stockMin().multiply(BigDecimal.valueOf(2));
            BigDecimal quantite = cible.subtract(alerte.disponible()).max(alerte.stockMin());
            Long daId = port.creerAutomatique(alerte.articleId(), quantite);
            if (daId == null || daId <= 0) {
                throw new IllegalStateException("Le module M1 n'a pas retourné une référence de DA valide");
            }
            jdbc.update("""
                    INSERT INTO stock_reapprovisionnement
                        (id_article, date_alerte, consommation_jour, jours_restants, quantite_demandee, id_demande_achat)
                    VALUES (?, CURRENT_DATE, ?, ?, ?, ?)
                    """, alerte.articleId(), alerte.consommationJour(), alerte.joursRestants(),
                    quantite, daId);
            String message = "Réapprovisionnement automatique demandé pour " + alerte.code()
                    + " : " + quantite.toPlainString() + " " + alerte.unite()
                    + (alerte.joursRestants() == null ? "" : " (" + alerte.joursRestants().toPlainString()
                    + " jours de stock restants)");
            notifications.notifierRole("ACHETEUR", message, "/stock/alertes");
            notifierParEmail(message);
        }
    }

    private List<AlerteStock> lireAlertes(int jours) {
        if (jours <= 0) throw new IllegalStateException("La fenêtre de consommation doit être positive");
        return jdbc.query("""
                WITH sorties AS (
                    SELECT id_article, SUM(quantite) AS quantite
                    FROM mouvement_stock
                    WHERE sens = 'SORTIE'
                      AND type IN ('SORTIE_SERVICE', 'LIVRAISON_CLIENT', 'RETOUR_FOURNISSEUR', 'REBUT')
                      AND date_mouvement >= CURRENT_DATE - (? * INTERVAL '1 day')
                    GROUP BY id_article
                ), disponibles AS (
                    SELECT id_article, SUM(quantite_disponible) AS quantite
                    FROM vue_stock_disponible
                    GROUP BY id_article
                )
                SELECT a.id, a.code, a.libelle, a.unite, a.stock_min, a.stock_max,
                       COALESCE(d.quantite, 0) AS disponible,
                       COALESCE(s.quantite, 0) / ? AS consommation_jour
                FROM article a
                LEFT JOIN sorties s ON s.id_article = a.id
                LEFT JOIN disponibles d ON d.id_article = a.id
                WHERE a.actif = true AND a.stock_min IS NOT NULL
                ORDER BY CASE WHEN COALESCE(d.quantite, 0) <= a.stock_min THEN 0 ELSE 1 END,
                         a.libelle
                """, (rs, row) -> {
            BigDecimal dispo = rs.getBigDecimal("disponible");
            BigDecimal consommation = rs.getBigDecimal("consommation_jour");
            BigDecimal joursRestants = consommation.signum() == 0 ? null
                    : dispo.divide(consommation, 2, RoundingMode.HALF_UP);
            BigDecimal seuil = rs.getBigDecimal("stock_min");
            return new AlerteStock(rs.getLong("id"), rs.getString("code"), rs.getString("libelle"),
                    rs.getString("unite"), dispo, seuil, rs.getBigDecimal("stock_max"),
                    consommation, joursRestants, dispo.compareTo(seuil) <= 0);
        }, jours, jours);
    }

    private boolean demandeAutomatiqueActive() {
        String valeur = jdbc.query("""
                SELECT valeur FROM parametre_systeme WHERE code = 'DA_AUTO_ACTIVE'
                """, (rs, row) -> rs.getString(1)).stream().findFirst().orElse("false");
        return "true".equalsIgnoreCase(valeur.trim()) || "1".equals(valeur.trim());
    }

    private void notifierParEmail(String message) {
        List<String> adresses = jdbc.query("""
                SELECT u.login FROM utilisateur u JOIN role r ON r.id = u.id_role
                WHERE r.code = 'ACHETEUR' AND u.actif = true AND u.login LIKE '%@%'
                """, (rs, row) -> rs.getString(1));
        for (String adresse : adresses) {
            emails.envoyer(adresse, "Alerte de réapprovisionnement stock", message);
        }
        if (adresses.isEmpty()) {
            log.warn("Aucun compte ACHETEUR avec une adresse e-mail n'est configuré pour l'alerte stock");
        }
    }

    public record AlerteStock(Long articleId, String code, String libelle, String unite,
                              BigDecimal disponible, BigDecimal stockMin, BigDecimal stockMax,
                              BigDecimal consommationJour, BigDecimal joursRestants, boolean sousSeuil) {}
}
