package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.LigneBonReception;
import mg.itu.rh.achat.model.StatutReception;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.stock.service.StockService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;


@Service
@RequiredArgsConstructor
@Transactional
public class ReceptionStockService {
    private final StockService stockService;
    private final JdbcTemplate jdbc;
    private final BonReceptionRepository brRepo;

    public void mettreAJourStockDepuisBR(Long idBR) {
        BonReception br = brRepo.findById(idBR)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() != StatutReception.RECEPTION_COMPLETE
                && br.getStatut() != StatutReception.RECEPTION_PARTIELLE) {
            throw new IllegalStateException("Le BR doit être réceptionné pour mettre à jour le stock");
        }

        Long depotId = depotReception();
        for (LigneBonReception ligne : br.getLignes()) {
            if (ligne.isEstConforme() && ligne.getQuantiteConforme() != null
                    && ligne.getQuantiteConforme() > 0) {
                Long articleId = trouverOuCreerArticle(ligne.getDesignation());
                stockService.enregistrerReception(articleId, depotId,
                        BigDecimal.valueOf(ligne.getQuantiteConforme()), null, null, null, ligne.getId());
            }
        }
    }

    @Transactional(readOnly = true)
    public BigDecimal getStockDisponible(Long idArticle) {
        if (idArticle == null) return BigDecimal.ZERO;
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(quantite_disponible), 0)
                FROM vue_stock_disponible WHERE id_article = ?
                """, BigDecimal.class, idArticle);
    }

    private Long trouverOuCreerArticle(String designation) {
        Long articleId = jdbc.query("""
                SELECT id FROM article WHERE lower(libelle) = lower(?) ORDER BY id LIMIT 1
                """, (rs, row) -> rs.getLong(1), designation).stream().findFirst().orElse(null);
        if (articleId != null) return articleId;

        String code = "BR-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        return jdbc.queryForObject("""
                INSERT INTO article (code, libelle, type, unite, taux_tva, actif, created_at, updated_at)
                VALUES (?, ?, 'FOURNITURE', 'U', 0, true, now(), now()) RETURNING id
                """, Long.class, code, designation);
    }

    private Long depotReception() {
        return jdbc.query("""
                SELECT id FROM depot
                WHERE actif = true AND type <> 'QUARANTAINE'
                ORDER BY CASE type WHEN 'MAGASIN' THEN 0 ELSE 1 END, id
                LIMIT 1
                """, (rs, row) -> rs.getLong(1)).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Aucun dépôt de réception actif n'est configuré"));
    }
}
