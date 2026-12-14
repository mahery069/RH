package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class StockService {

    private static final String ROLE_STOCK = "MAGASINIER";
    private final JdbcTemplate jdbc;
    private final AccessGuard guard;
    private final UtilisateurCourant utilisateur;
    private final JournalService journal;
    private final InventaireLivePublisher livePublisher;
    private final ParametreService parametres;

    private static final RowMapper<Article> ARTICLE_MAPPER = (rs, row) -> new Article(
            rs.getLong("id"), rs.getString("code"), rs.getString("code_barre"),
            rs.getString("libelle"), rs.getString("categorie"), rs.getString("type"),
            rs.getString("unite"), rs.getBigDecimal("stock_min"), rs.getBigDecimal("stock_max"),
            rs.getBigDecimal("prix_vente"), rs.getBigDecimal("taux_tva"), rs.getBoolean("actif"));

    private static final RowMapper<Depot> DEPOT_MAPPER = (rs, row) ->
            new Depot(rs.getLong("id"), rs.getString("code"), rs.getString("libelle"),
                    rs.getString("type"), rs.getBoolean("actif"));

    private static final RowMapper<StockLigne> STOCK_MAPPER = (rs, row) ->
            new StockLigne(rs.getLong("id_article"), rs.getString("code"), rs.getString("libelle"),
                    rs.getString("unite"), rs.getLong("id_depot"), rs.getString("depot"),
                    rs.getBigDecimal("quantite_physique"), rs.getBigDecimal("quantite_reservee"),
                    rs.getBigDecimal("quantite_quarantaine"), rs.getBigDecimal("quantite_disponible"),
                    rs.getBigDecimal("cump"), rs.getBigDecimal("stock_min"));

    private static final RowMapper<Mouvement> MOUVEMENT_MAPPER = (rs, row) ->
            new Mouvement(rs.getLong("id"), rs.getTimestamp("date_mouvement").toLocalDateTime(),
                    rs.getString("article"), rs.getString("depot"), rs.getString("type"),
                    rs.getString("sens"), rs.getBigDecimal("quantite"), rs.getString("lot"),
                    rs.getString("document_type"), rs.getLong("document_id"));

    @Transactional(readOnly = true)
    public List<Article> articles(String recherche, Long depotId) {
        requireStockRole();
        String terme = recherche == null ? "" : recherche.trim();
        if (depotId == null) {
            return jdbc.query("""
                    SELECT * FROM article
                    WHERE (? = '' OR code ILIKE '%' || ? || '%' OR libelle ILIKE '%' || ? || '%')
                    ORDER BY libelle, code
                    """, ARTICLE_MAPPER, terme, terme, terme);
        }
        return jdbc.query("""
                SELECT DISTINCT a.* FROM article a
                LEFT JOIN mouvement_stock m ON m.id_article = a.id
                WHERE (? = '' OR a.code ILIKE '%' || ? || '%' OR a.libelle ILIKE '%' || ? || '%')
                  AND (m.id_depot = ? OR NOT EXISTS (
                      SELECT 1 FROM mouvement_stock mx WHERE mx.id_article = a.id))
                ORDER BY a.libelle, a.code
                """, ARTICLE_MAPPER, terme, terme, terme, depotId);
    }

    @Transactional(readOnly = true)
    public List<Depot> depots() {
        requireStockRole();
        return jdbc.query("SELECT * FROM depot ORDER BY libelle", DEPOT_MAPPER);
    }

    @Transactional(readOnly = true)
    public List<StockLigne> stocks(Long articleId, Long depotId) {
        requireStockRole();
        return jdbc.query("""
                SELECT v.id_article, a.code, a.libelle, a.unite, v.id_depot, d.libelle AS depot,
                       v.quantite_physique, v.quantite_reservee, v.quantite_quarantaine,
                       v.quantite_disponible, sv.cump, a.stock_min
                FROM vue_stock_disponible v
                JOIN article a ON a.id = v.id_article
                JOIN depot d ON d.id = v.id_depot
                LEFT JOIN stock_valorisation sv ON sv.id_article = a.id
                WHERE (CAST(? AS BIGINT) IS NULL OR a.id = ?) AND (CAST(? AS BIGINT) IS NULL OR d.id = ?)
                ORDER BY a.libelle, d.libelle
                """, STOCK_MAPPER, articleId, articleId, depotId, depotId);
    }

    @Transactional(readOnly = true)
    public StockLigne ficheStock(Long articleId, Long depotId) {
        return stocks(articleId, depotId).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Article ou dépôt introuvable"));
    }

    @Transactional(readOnly = true)
    public List<Mouvement> mouvements(Long articleId, Long depotId) {
        requireStockRole();
        return jdbc.query("""
                SELECT m.id, m.date_mouvement, a.libelle AS article, d.libelle AS depot,
                       m.type, m.sens, m.quantite, m.lot, m.document_type, m.document_id
                FROM mouvement_stock m
                JOIN article a ON a.id = m.id_article
                JOIN depot d ON d.id = m.id_depot
                WHERE (CAST(? AS BIGINT) IS NULL OR m.id_article = ?)
                  AND (CAST(? AS BIGINT) IS NULL OR m.id_depot = ?)
                ORDER BY m.date_mouvement DESC, m.id DESC
                LIMIT 200
                """, MOUVEMENT_MAPPER, articleId, articleId, depotId, depotId);
    }

    @Transactional(readOnly = true)
    public List<EvolutionStock> evolution(Long articleId, Long depotId) {
        requireStockRole();
        return jdbc.query("""
                SELECT jour::date AS jour, COALESCE((
                    SELECT SUM(CASE WHEN m.sens = 'ENTREE' THEN m.quantite ELSE -m.quantite END)
                    FROM mouvement_stock m
                    WHERE m.id_article = ? AND m.date_mouvement < jour + INTERVAL '1 day'
                      AND (CAST(? AS BIGINT) IS NULL OR m.id_depot = ?)
                ), 0) AS physique
                FROM generate_series(CURRENT_DATE - 29, CURRENT_DATE, INTERVAL '1 day') AS dates(jour)
                ORDER BY jour
                """, (rs, row) -> new EvolutionStock(rs.getDate("jour").toLocalDate(),
                rs.getBigDecimal("physique")), articleId, depotId, depotId);
    }

    public Long enregistrerArticle(ArticleForm form) {
        requireStockRole();
        String code = texteObligatoire(form.code(), 50, "Le code");
        String libelle = texteObligatoire(form.libelle(), 200, "Le libellé");
        String type = valeurParmi(form.type(), "MATIERE_PREMIERE", "FOURNITURE", "PRODUIT_FINI");
        String unite = texteObligatoire(form.unite(), 30, "L'unité");
        verifierPositifOuNull(form.stockMin(), "Le stock minimum");
        verifierPositifOuNull(form.stockMax(), "Le stock maximum");
        verifierPositifOuNull(form.prixVente(), "Le prix de vente");
        if (form.tauxTva() == null || form.tauxTva().signum() < 0
                || form.tauxTva().compareTo(new BigDecimal("100")) > 0) {
            throw new RegleMetierException("Le taux de TVA doit être compris entre 0 et 100");
        }
        if (form.stockMin() != null && form.stockMax() != null
                && form.stockMin().compareTo(form.stockMax()) > 0) {
            throw new RegleMetierException("Le stock minimum ne peut pas dépasser le stock maximum");
        }
        if (form.id() == null) {
            Long id = jdbc.queryForObject("""
                    INSERT INTO article (code, code_barre, libelle, categorie, type, unite,
                                         stock_min, stock_max, prix_vente, taux_tva, actif, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, true, now(), now()) RETURNING id
                    """, Long.class, code, form.codeBarre(), libelle, form.categorie(), type,
                    unite, form.stockMin(), form.stockMax(), form.prixVente(), form.tauxTva());
            journal.enregistrer("ARTICLE", id, "CREER", null, code, null);
            return id;
        }
        Article ancien = jdbc.query("SELECT * FROM article WHERE id = ?", ARTICLE_MAPPER, form.id())
                .stream().findFirst().orElseThrow(() -> new RegleMetierException("Article introuvable"));
        jdbc.update("""
                UPDATE article SET code = ?, code_barre = ?, libelle = ?, categorie = ?, type = ?,
                                   unite = ?, stock_min = ?, stock_max = ?, prix_vente = ?,
                                   taux_tva = ?, updated_at = now()
                WHERE id = ?
                """, code, form.codeBarre(), libelle, form.categorie(), type, unite,
                form.stockMin(), form.stockMax(), form.prixVente(), form.tauxTva(), form.id());
        journal.enregistrer("ARTICLE", form.id(), "MODIFIER", ancien.code(), code, null);
        return form.id();
    }

    public void activerArticle(Long id, boolean actif) {
        requireStockRole();
        int updated = jdbc.update("UPDATE article SET actif = ?, updated_at = now() WHERE id = ?", actif, id);
        if (updated != 1) throw new RegleMetierException("Article introuvable");
        journal.enregistrer("ARTICLE", id, actif ? "ACTIVER" : "DESACTIVER", null, Boolean.toString(actif), null);
    }

    public Long creerDepot(String code, String libelle, String type) {
        requireStockRole();
        code = texteObligatoire(code, 50, "Le code");
        libelle = texteObligatoire(libelle, 150, "Le libellé");
        type = valeurParmi(type, "MAGASIN", "PRODUCTION", "QUARANTAINE");
        Long id = jdbc.queryForObject("""
                INSERT INTO depot (code, libelle, type, actif, created_at, updated_at)
                VALUES (?, ?, ?, true, now(), now()) RETURNING id
                """, Long.class, code, libelle, type);
        journal.enregistrer("DEPOT", id, "CREER", null, code, null);
        return id;
    }

    public void activerDepot(Long id, boolean actif) {
        requireStockRole();
        if (!actif) {
            BigDecimal physique = jdbc.queryForObject("""
                    SELECT COALESCE(sum(quantite_physique), 0)
                    FROM vue_stock_disponible WHERE id_depot = ?
                    """, BigDecimal.class, id);
            BigDecimal reserve = jdbc.queryForObject("""
                    SELECT COALESCE(sum(quantite_reservee), 0)
                    FROM vue_stock_disponible WHERE id_depot = ?
                    """, BigDecimal.class, id);
            if (physique.signum() > 0 || reserve.signum() > 0) {
                throw new RegleMetierException("Un dépôt avec du stock ou des réservations ne peut pas être désactivé");
            }
        }
        int updated = jdbc.update("UPDATE depot SET actif = ?, updated_at = now() WHERE id = ?", actif, id);
        if (updated != 1) throw new RegleMetierException("Dépôt introuvable");
        journal.enregistrer("DEPOT", id, actif ? "ACTIVER" : "DESACTIVER", null, Boolean.toString(actif), null);
    }

    public boolean mouvement(MouvementForm form) {
        requireStockRole();
        Objects.requireNonNull(form, "Les informations du mouvement sont obligatoires");
        if (form.articleId() == null || form.depotId() == null || form.quantite() == null
                || form.quantite().signum() <= 0) {
            throw new RegleMetierException("L'article, le dépôt et une quantité positive sont obligatoires");
        }
        String type = valeurParmi(form.type(), "SORTIE_SERVICE", "RETOUR_FOURNISSEUR",
                "RETOUR_CLIENT", "REBUT", "AJUSTEMENT");
        String motif = texteObligatoire(form.motif(), 1000, "Le motif");
        String sens = "RETOUR_CLIENT".equals(type) || "AJUSTEMENT".equals(type) && "ENTREE".equals(form.sens())
                ? "ENTREE" : "SORTIE";
        if ("AJUSTEMENT".equals(type) && !"ENTREE".equals(form.sens()) && !"SORTIE".equals(form.sens())) {
            throw new RegleMetierException("Choisissez le sens de l'ajustement");
        }
        BigDecimal cout = form.coutUnitaire() == null ? cump(form.articleId()) : form.coutUnitaire();
        BigDecimal seuil = parametres.getDecimal("SEUIL_APPROBATION_AJUSTEMENT")
                .orElse(new BigDecimal("200000"));
        boolean approbationRequise = ("AJUSTEMENT".equals(type) || "REBUT".equals(type))
                && form.quantite().multiply(cout).compareTo(seuil) > 0;
        Long operationId = jdbc.queryForObject("""
                INSERT INTO operation_stock
                    (reference, type, motif, id_utilisateur, id_article, id_depot, sens,
                     quantite, cout_unitaire, lot, date_peremption, statut)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, "OP-" + UUID.randomUUID(), type, motif, utilisateur.getId(),
                form.articleId(), form.depotId(), sens, form.quantite(), cout, form.lot(),
                form.datePeremption(), approbationRequise ? "EN_ATTENTE_APPROBATION" : "EN_COURS");
        if (approbationRequise) {
            journal.enregistrer("OPERATION_STOCK", operationId, "SOUMETTRE_APPROBATION", null,
                    type + " " + form.quantite(), motif);
            return true;
        }
        executerOperation(operationId, form.articleId(), form.depotId(), form.quantite(), cout,
                form.lot(), form.datePeremption(), type, sens);
        return false;
    }

    @Transactional(readOnly = true)
    public List<OperationStock> operationsEnAttente() {
        requireApproverRole();
        return jdbc.query("""
                SELECT o.id, o.reference, o.type, o.motif, o.quantite, o.cout_unitaire,
                       o.sens, a.code, a.libelle AS article, d.libelle AS depot, u.login AS demandeur
                FROM operation_stock o JOIN article a ON a.id = o.id_article
                JOIN depot d ON d.id = o.id_depot
                JOIN utilisateur u ON u.id = o.id_utilisateur
                WHERE o.statut = 'EN_ATTENTE_APPROBATION'
                ORDER BY o.created_at, o.id
                """, (rs, row) -> new OperationStock(rs.getLong("id"), rs.getString("reference"),
                rs.getString("type"), rs.getString("motif"), rs.getBigDecimal("quantite"),
                rs.getBigDecimal("cout_unitaire"), rs.getString("sens"), rs.getString("code"),
                rs.getString("article"), rs.getString("depot"), rs.getString("demandeur")));
    }

    @Transactional(readOnly = true)
    public boolean peutApprouver() {
        return guard.hasRole("ADMIN") || guard.hasRole("RH") || guard.hasRole("DIRECTION")
                || guard.hasRole("FINANCE") || guard.hasRole(ROLE_STOCK)
                || guard.hasRole("DIRECTEUR_FINANCIER");
    }

    public void deciderOperation(Long id, boolean approuver, String motif) {
        requireApproverRole();
        String decisionMotif = texteObligatoire(motif, 1000, "Le motif de décision");
        OperationStockOperation operation = jdbc.query("""
                SELECT id, id_article, id_depot, quantite, cout_unitaire, lot, date_peremption,
                       type, sens, statut, id_utilisateur
                FROM operation_stock WHERE id = ? FOR UPDATE
                """, (rs, row) -> new OperationStockOperation(rs.getLong("id"), rs.getLong("id_article"),
                rs.getLong("id_depot"), rs.getBigDecimal("quantite"), rs.getBigDecimal("cout_unitaire"),
                rs.getString("lot"), rs.getDate("date_peremption") == null ? null
                : rs.getDate("date_peremption").toLocalDate(), rs.getString("type"), rs.getString("sens"),
                rs.getString("statut"), rs.getLong("id_utilisateur")), id)
                .stream().findFirst().orElseThrow(() -> new RegleMetierException("Opération introuvable"));
        if (!"EN_ATTENTE_APPROBATION".equals(operation.statut())) {
            throw new RegleMetierException("Cette opération a déjà été décidée");
        }
        if (Objects.equals(operation.demandeurId(), utilisateur.getId())) {
            throw new RegleMetierException("L'approbateur doit être différent du demandeur");
        }
        jdbc.update("""
                UPDATE operation_stock SET statut = ?, id_approbateur = ?, date_decision = now(),
                                           motif_decision = ?
                WHERE id = ?
                """, approuver ? "APPROUVEE" : "REJETEE", utilisateur.getId(), decisionMotif, id);
        if (approuver) {
            executerOperation(id, operation.articleId(), operation.depotId(), operation.quantite(),
                    operation.cout(), operation.lot(), operation.datePeremption(), operation.type(), operation.sens());
        }
        journal.enregistrer("OPERATION_STOCK", id, approuver ? "APPROUVER" : "REJETER",
                "EN_ATTENTE_APPROBATION", approuver ? "EXECUTEE" : "REJETEE", decisionMotif);
    }

    public void enregistrerReception(Long articleId, Long depotId, BigDecimal quantite,
                                     BigDecimal cout, String lot, LocalDate datePeremption,
                                     Long ligneReceptionId) {
        requireStockRole();
        if (ligneReceptionId == null) {
            throw new RegleMetierException("La réception doit référencer sa ligne de réception M3");
        }
        mouvementInterne(articleId, depotId, quantite, cout, lot, datePeremption,
                "RECEPTION", "ENTREE", "LIGNE_RECEPTION", ligneReceptionId, ligneReceptionId, false);
    }

    public void sortirPourLivraison(Long articleId, Long depotId, BigDecimal quantite,
                                    Long livraisonId, Long ligneLivraisonId) {
        requireStockRole();
        BigDecimal restant = quantite;
        List<Lot> disponiblesParLot = lots(articleId, depotId);
        for (Lot lot : disponiblesParLot) {
            if (restant.signum() <= 0) break;
            BigDecimal preleve = restant.min(lot.quantite());
            mouvementInterne(articleId, depotId, preleve, null, lot.numero(), null,
                    "LIVRAISON_CLIENT", "SORTIE", "LIVRAISON_CLIENT", livraisonId,
                    ligneLivraisonId, false);
            restant = restant.subtract(preleve);
        }
        if (restant.signum() > 0) {
            mouvementInterne(articleId, depotId, restant, null, null, null,
                    "LIVRAISON_CLIENT", "SORTIE", "LIVRAISON_CLIENT", livraisonId,
                    ligneLivraisonId, false);
        }
    }

    public void transferer(TransfertForm form) {
        requireStockRole();
        if (form.depotSourceId() == null || form.depotCibleId() == null
                || form.depotSourceId().equals(form.depotCibleId())) {
            throw new RegleMetierException("Sélectionnez deux dépôts différents");
        }
        String motif = texteObligatoire(form.motif(), 500, "Le motif");
        Long transfertId = jdbc.queryForObject("SELECT nextval('transfert_stock_id_seq')", Long.class);
        long sortie = mouvementInterne(form.articleId(), form.depotSourceId(), form.quantite(),
                null, form.lot(), null, "TRANSFERT", "SORTIE", "TRANSFERT", transfertId, null, false);
        long entree = mouvementInterne(form.articleId(), form.depotCibleId(), form.quantite(),
                null, form.lot(), null, "TRANSFERT", "ENTREE", "TRANSFERT", transfertId, null, false);
        jdbc.update("""
                INSERT INTO transfert_stock (id, id_article, id_depot_source, id_depot_cible, quantite,
                                             lot, motif, id_utilisateur, id_mouvement_sortie, id_mouvement_entree)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, transfertId, form.articleId(), form.depotSourceId(), form.depotCibleId(),
                form.quantite(), form.lot(), motif, utilisateur.getId(), sortie, entree);
        journal.enregistrer("TRANSFERT_STOCK", transfertId, "TRANSFERER", null,
                form.depotSourceId() + " -> " + form.depotCibleId(), motif);
    }

    public void mettreEnQuarantaine(Long articleId, Long depotId, BigDecimal quantite,
                                    String motif, String origine, String lot, LocalDate datePeremption) {
        requireStockRole();
        String raison = texteObligatoire(motif, 1000, "Le motif");
        String source = texteObligatoire(origine, 100, "L'origine");
        Long depotQuarantaine = jdbc.query("SELECT id FROM depot WHERE type = 'QUARANTAINE' AND actif = true ORDER BY id LIMIT 1",
                (rs, row) -> rs.getLong(1)).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Créez d'abord un dépôt de type QUARANTAINE"));
        Long id = jdbc.queryForObject("""
                INSERT INTO quarantaine (id_article, id_depot, quantite, lot, motif, origine, id_demandeur)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, articleId, depotQuarantaine, quantite, lot, raison, source, utilisateur.getId());
        mouvementInterne(articleId, depotId, quantite, null, lot, datePeremption,
                "QUARANTAINE", "SORTIE", "QUARANTAINE", id, null, false);
        mouvementInterne(articleId, depotQuarantaine, quantite, null, lot, datePeremption,
                "QUARANTAINE", "ENTREE", "QUARANTAINE", id, null, false);
        journal.enregistrer("QUARANTAINE", id, "MISE_EN_QUARANTAINE", null, raison, source);
    }

    public void deciderQuarantaine(Long id, boolean liberer, Long depotCibleId, String motif) {
        requireApproverRole();
        String raison = texteObligatoire(motif, 1000, "Le motif de décision");
        Quarantaine q = jdbc.query("""
                SELECT id, id_article, id_depot, quantite, lot, origine, statut, id_demandeur
                FROM quarantaine WHERE id = ? FOR UPDATE
                """, (rs, row) -> new Quarantaine(rs.getLong("id"), rs.getLong("id_article"),
                rs.getLong("id_depot"), rs.getBigDecimal("quantite"), rs.getString("lot"), null, rs.getString("origine"),
                rs.getString("statut"), rs.getLong("id_demandeur"), null, null, null), id)
                .stream().findFirst().orElseThrow(() -> new RegleMetierException("Ligne de quarantaine introuvable"));
        if (!"EN_QUARANTAINE".equals(q.statut())) {
            throw new RegleMetierException("Cette ligne de quarantaine a déjà été décidée");
        }
        if (Objects.equals(q.demandeurId(), utilisateur.getId())) {
            throw new RegleMetierException("Le décideur doit être différent du demandeur");
        }
        if (liberer) {
            if (depotCibleId == null) throw new RegleMetierException("Sélectionnez le dépôt de destination");
            Long depotType = jdbc.query("""
                    SELECT id FROM depot WHERE id = ? AND actif = true AND type <> 'QUARANTAINE'
                    """, (rs, row) -> rs.getLong(1), depotCibleId).stream().findFirst()
                    .orElseThrow(() -> new RegleMetierException("Le dépôt cible est introuvable ou inactif"));
            jdbc.update("""
                    UPDATE quarantaine SET statut = 'LIBEREE', id_decideur = ?, motif_decision = ?, updated_at = now()
                    WHERE id = ?
                    """, utilisateur.getId(), raison, id);
            LocalDate datePeremption = q.lot() == null ? null : jdbc.query("""
                    SELECT date_peremption FROM stock_lot
                    WHERE id_article = ? AND id_depot = ? AND numero = ?
                    """, (rs, row) -> rs.getDate(1) == null ? null : rs.getDate(1).toLocalDate(),
                    q.articleId(), q.depotId(), q.lot()).stream().findFirst().orElse(null);
            mouvementInterne(q.articleId(), q.depotId(), q.quantite(), null, q.lot(), datePeremption,
                    "LIBERATION_QUARANTAINE", "SORTIE", "QUARANTAINE", id, null, false);
            mouvementInterne(q.articleId(), depotCibleId, q.quantite(), null, q.lot(), datePeremption,
                    "LIBERATION_QUARANTAINE", "ENTREE", "QUARANTAINE", id, null, false);
        } else {
            jdbc.update("""
                    UPDATE quarantaine SET statut = 'REBUTEE', id_decideur = ?, motif_decision = ?, updated_at = now()
                    WHERE id = ?
                    """, utilisateur.getId(), raison, id);
            mouvementInterne(q.articleId(), q.depotId(), q.quantite(), null, q.lot(), null,
                    "REBUT", "SORTIE", "QUARANTAINE", id, null, false);
        }
        journal.enregistrer("QUARANTAINE", id, liberer ? "LIBERER" : "REBUTER",
                "EN_QUARANTAINE", liberer ? "LIBEREE" : "REBUTEE", raison);
    }

    public Long ouvrirInventaire(String numero, Long depotId, String type) {
        requireStockRole();
        String reference = texteObligatoire(numero, 50, "La référence");
        type = valeurParmi(type, "TOTAL", "TOURNANT");
        Long ouvert = jdbc.query("""
                SELECT id FROM inventaire WHERE id_depot = ? AND statut IN ('OUVERT', 'COMPTE', 'RAPPROCHE')
                """, (rs, row) -> rs.getLong(1), depotId).stream().findFirst().orElse(null);
        if (ouvert != null) throw new RegleMetierException("Un inventaire est déjà ouvert pour ce dépôt");
        Long id = jdbc.queryForObject("""
                INSERT INTO inventaire (numero, id_depot, type, id_ouvert_par, date_inventaire, statut, created_at, updated_at)
                VALUES (?, ?, ?, ?, CURRENT_DATE, 'OUVERT', now(), now()) RETURNING id
                """, Long.class, reference, depotId, type, utilisateur.getId());
        jdbc.update("""
                INSERT INTO inventaire_ligne (id_inventaire, id_article, qte_theorique, created_at, updated_at)
                SELECT ?, a.id, COALESCE(v.quantite_physique, 0), now(), now()
                FROM article a
                LEFT JOIN vue_stock_disponible v ON v.id_article = a.id AND v.id_depot = ?
                WHERE a.actif = true AND (? = 'TOTAL' OR COALESCE(v.quantite_physique, 0) > 0)
                """, id, depotId, type);
        journal.enregistrer("INVENTAIRE", id, "OUVRIR", null, reference, null);
        return id;
    }

    public void compterInventaire(Long ligneId, BigDecimal quantite, String motif) {
        requireStockRole();
        if (quantite == null || quantite.signum() < 0) {
            throw new RegleMetierException("La quantité comptée doit être positive ou nulle");
        }
        int updated = jdbc.update("""
                UPDATE inventaire_ligne il
                SET qte_comptee = ?, ecart = ? - il.qte_theorique,
                    valeur_ecart = (? - il.qte_theorique) * COALESCE(
                        (SELECT sv.cump FROM stock_valorisation sv WHERE sv.id_article = il.id_article), 0),
                    motif = ?, updated_at = now()
                FROM inventaire i
                WHERE il.id = ? AND il.id_inventaire = i.id AND i.statut = 'OUVERT'
                """, quantite, quantite, quantite, motif, ligneId);
        if (updated != 1) throw new RegleMetierException("Ligne introuvable ou inventaire déjà fermé");
        Long inventaireId = jdbc.queryForObject("SELECT id_inventaire FROM inventaire_ligne WHERE id = ?",
                Long.class, ligneId);
        Long nonCompte = jdbc.queryForObject("""
                SELECT count(*) FROM inventaire_ligne WHERE id_inventaire = ? AND qte_comptee IS NULL
                """, Long.class, inventaireId);
        if (nonCompte == 0) {
            jdbc.update("UPDATE inventaire SET statut = 'COMPTE', updated_at = now() WHERE id = ? AND statut = 'OUVERT'",
                    inventaireId);
        }
        InventaireLigne ligne = lignesInventaire(inventaireId).stream()
                .filter(item -> item.id().equals(ligneId)).findFirst()
                .orElseThrow(() -> new RegleMetierException("Ligne d'inventaire introuvable"));
        Inventaire progression = inventaires().stream().filter(item -> item.id().equals(inventaireId)).findFirst()
                .orElseThrow(() -> new RegleMetierException("Inventaire introuvable"));
        livePublisher.publier(inventaireId, new InventaireLivePublisher.ComptageEvent(
                ligne.id(), ligne.code(), ligne.article(), ligne.unite(), ligne.comptee().toPlainString(),
                ligne.ecart().toPlainString(), ligne.valeurEcart().toPlainString(),
                progression.lignesComptees(), progression.totalLignes(), progression.valeurEcart().toPlainString()));
    }

    public void approuverInventaire(Long inventaireId) {
        requireApproverRole();
        InventaireValidation inventaire = jdbc.query("""
                SELECT id, id_depot, statut, id_ouvert_par FROM inventaire WHERE id = ? FOR UPDATE
                """, (rs, row) -> new InventaireValidation(rs.getLong("id"), rs.getLong("id_depot"),
                rs.getString("statut"), rs.getLong("id_ouvert_par")), inventaireId)
                .stream().findFirst().orElseThrow(() -> new RegleMetierException("Inventaire introuvable"));
        if (!"COMPTE".equals(inventaire.statut()) && !"RAPPROCHE".equals(inventaire.statut())) {
            throw new RegleMetierException("Terminez le comptage de toutes les lignes avant l'approbation");
        }
        if (Objects.equals(inventaire.ouvertPar(), utilisateur.getId())) {
            throw new RegleMetierException("L'approbateur doit être différent de l'ouvreur de l'inventaire");
        }
        jdbc.update("""
                UPDATE inventaire SET statut = 'RAPPROCHE', updated_at = now() WHERE id = ?
                """, inventaireId);
        List<Correction> corrections = jdbc.query("""
                SELECT il.id, il.id_article, il.ecart, il.motif, COALESCE(sv.cump, 0) AS cump
                FROM inventaire_ligne il
                LEFT JOIN stock_valorisation sv ON sv.id_article = il.id_article
                WHERE il.id_inventaire = ? AND il.ecart <> 0
                """, (rs, row) -> new Correction(rs.getLong("id"), rs.getLong("id_article"),
                rs.getBigDecimal("ecart"), rs.getString("motif"), rs.getBigDecimal("cump")), inventaireId);
        for (Correction c : corrections) {
            if (c.motif() == null || c.motif().isBlank()) {
                throw new RegleMetierException("Ajoutez un motif pour chaque écart avant l'approbation");
            }
            mouvementInterne(c.articleId(), inventaire.depotId(), c.ecart().abs(),
                    c.cump(), null, null, "AJUSTEMENT",
                    c.ecart().signum() > 0 ? "ENTREE" : "SORTIE",
                    "INVENTAIRE", inventaireId, c.ligneId(), true);
        }
        jdbc.update("""
                UPDATE inventaire SET statut = 'APPROUVE', id_approbateur = ?, date_approbation = now(),
                                      updated_at = now()
                WHERE id = ?
                """, utilisateur.getId(), inventaireId);
        journal.enregistrer("INVENTAIRE", inventaireId, "APPROUVER", "COMPTE", "APPROUVE", null);
    }

    public void terminerComptageInventaire(Long inventaireId) {
        requireStockRole();
        Long nonCompte = jdbc.queryForObject("""
                SELECT count(*) FROM inventaire_ligne
                WHERE id_inventaire = ? AND qte_comptee IS NULL
                """, Long.class, inventaireId);
        if (nonCompte != 0) {
            throw new RegleMetierException("Toutes les lignes doivent être comptées avant de terminer");
        }
        int updated = jdbc.update("""
                UPDATE inventaire SET statut = 'RAPPROCHE', updated_at = now()
                WHERE id = ? AND statut = 'COMPTE'
                """, inventaireId);
        if (updated != 1) {
            throw new RegleMetierException("Inventaire introuvable ou comptage déjà terminé");
        }
        journal.enregistrer("INVENTAIRE", inventaireId, "RAPPROCHER", "COMPTE", "RAPPROCHE", null);
    }

    public void cloturerInventaire(Long inventaireId) {
        requireApproverRole();
        int updated = jdbc.update("""
                UPDATE inventaire SET statut = 'CLOTURE', updated_at = now()
                WHERE id = ? AND statut = 'APPROUVE'
                  AND id_approbateur IS NOT NULL
                """, inventaireId);
        if (updated != 1) {
            throw new RegleMetierException("Seul un inventaire approuvé peut être clôturé");
        }
        journal.enregistrer("INVENTAIRE", inventaireId, "CLOTURER", "APPROUVE", "CLOTURE", null);
    }

    public long dispatchDa(Long demandeAchatId, Long articleId, Long depotId, BigDecimal quantite,
                           String motif) {
        requireStockRole();
        if (demandeAchatId == null || demandeAchatId <= 0) {
            throw new RegleMetierException("La demande d'achat d'origine est obligatoire");
        }
        texteObligatoire(motif, 1000, "Le motif");
        return mouvementInterne(articleId, depotId, quantite, null, null, null,
                "SORTIE_SERVICE", "SORTIE", "DEMANDE_ACHAT", demandeAchatId, null, false);
    }

    @Transactional(readOnly = true)
    public List<Quarantaine> quarantaine() {
        requireStockRole();
        return jdbc.query("""
                SELECT q.id, q.id_article, q.id_depot, q.quantite, q.lot, q.motif, q.origine, q.statut,
                       a.libelle AS article, d.libelle AS depot
                FROM quarantaine q JOIN article a ON a.id = q.id_article
                JOIN depot d ON d.id = q.id_depot
                ORDER BY CASE q.statut WHEN 'EN_QUARANTAINE' THEN 0 ELSE 1 END, q.created_at DESC
                """, (rs, row) -> new Quarantaine(rs.getLong("id"), rs.getLong("id_article"),
                rs.getLong("id_depot"), rs.getBigDecimal("quantite"), rs.getString("lot"), rs.getString("motif"),
                rs.getString("origine"), rs.getString("statut"), null, rs.getString("article"),
                rs.getString("depot"), null));
    }

    @Transactional(readOnly = true)
    public List<InventaireLigne> lignesInventaire(Long inventaireId) {
        requireStockRole();
        return jdbc.query("""
                SELECT il.id, il.id_article, a.code, a.libelle, a.unite, il.qte_theorique,
                       il.qte_comptee, il.ecart, il.valeur_ecart, il.motif
                FROM inventaire_ligne il JOIN article a ON a.id = il.id_article
                WHERE il.id_inventaire = ? ORDER BY a.libelle
                """, (rs, row) -> new InventaireLigne(rs.getLong("id"), rs.getLong("id_article"),
                rs.getString("code"), rs.getString("libelle"), rs.getString("unite"),
                rs.getBigDecimal("qte_theorique"), rs.getBigDecimal("qte_comptee"),
                rs.getBigDecimal("ecart"), rs.getBigDecimal("valeur_ecart"), rs.getString("motif")),
                inventaireId);
    }

    @Transactional(readOnly = true)
    public InventaireLigne trouverLigneInventaireParCode(Long inventaireId, String code) {
        requireStockRole();
        if (code == null || code.isBlank()) throw new RegleMetierException("Le code scanné est vide");
        List<InventaireLigne> lignes = jdbc.query("""
                SELECT il.id, il.id_article, a.code, a.libelle, a.unite, il.qte_theorique,
                       il.qte_comptee, il.ecart, il.valeur_ecart, il.motif
                FROM inventaire_ligne il JOIN article a ON a.id = il.id_article
                JOIN inventaire i ON i.id = il.id_inventaire
                WHERE il.id_inventaire = ? AND i.statut = 'OUVERT'
                  AND (a.code = ? OR a.code_barre = ?)
                """, (rs, row) -> new InventaireLigne(rs.getLong("id"), rs.getLong("id_article"),
                rs.getString("code"), rs.getString("libelle"), rs.getString("unite"),
                rs.getBigDecimal("qte_theorique"), rs.getBigDecimal("qte_comptee"),
                rs.getBigDecimal("ecart"), rs.getBigDecimal("valeur_ecart"), rs.getString("motif")),
                inventaireId, code.trim(), code.trim());
        if (lignes.isEmpty()) throw new RegleMetierException("Aucun article de cet inventaire ne correspond au code scanné");
        if (lignes.size() > 1) throw new RegleMetierException("Le code scanné correspond à plusieurs articles");
        return lignes.get(0);
    }

    @Transactional(readOnly = true)
    public List<Inventaire> inventaires() {
        requireStockRole();
        return jdbc.query("""
                SELECT i.id, i.numero, i.id_depot, d.libelle AS depot, i.date_inventaire, i.type, i.statut,
                       i.id_ouvert_par, count(il.id) AS total_lignes,
                       count(il.qte_comptee) AS lignes_comptees,
                       COALESCE(sum(il.valeur_ecart), 0) AS valeur_ecart
                FROM inventaire i JOIN depot d ON d.id = i.id_depot
                LEFT JOIN inventaire_ligne il ON il.id_inventaire = i.id
                GROUP BY i.id, d.libelle
                ORDER BY i.date_inventaire DESC
                """, (rs, row) -> new Inventaire(rs.getLong("id"), rs.getString("numero"),
                rs.getLong("id_depot"), rs.getString("depot"), rs.getTimestamp("date_inventaire").toLocalDateTime(),
                rs.getString("type"), rs.getString("statut"), rs.getLong("id_ouvert_par"),
                rs.getLong("total_lignes"), rs.getLong("lignes_comptees"), rs.getBigDecimal("valeur_ecart")));
    }

    @Transactional(readOnly = true)
    public List<Lot> lots(Long articleId, Long depotId) {
        requireStockRole();
        return jdbc.query("""
                SELECT l.id_article, l.id_depot, l.numero, l.date_peremption,
                       COALESCE(sum(CASE WHEN m.sens = 'ENTREE' THEN m.quantite ELSE -m.quantite END), 0) AS quantite
                FROM stock_lot l
                LEFT JOIN mouvement_stock m ON m.id_article = l.id_article AND m.id_depot = l.id_depot
                                            AND m.lot = l.numero
                WHERE (CAST(? AS BIGINT) IS NULL OR l.id_article = ?)
                  AND (CAST(? AS BIGINT) IS NULL OR l.id_depot = ?)
                GROUP BY l.id_article, l.id_depot, l.numero, l.date_peremption
                HAVING sum(CASE WHEN m.sens = 'ENTREE' THEN m.quantite ELSE -m.quantite END) > 0
                ORDER BY l.date_peremption NULLS LAST, l.numero
                """, (rs, row) -> new Lot(rs.getLong("id_article"), rs.getLong("id_depot"),
                rs.getString("numero"), rs.getDate("date_peremption") == null ? null
                : rs.getDate("date_peremption").toLocalDate(), rs.getBigDecimal("quantite")),
                articleId, articleId, depotId, depotId);
    }

    private long mouvementInterne(Long articleId, Long depotId, BigDecimal quantite, BigDecimal cout,
                                  String lot, LocalDate datePeremption, String type, String sens,
                                  String documentType, Long documentId, Long ligneId, boolean inventaireAutorise) {
        if (articleId == null || depotId == null || quantite == null || quantite.signum() <= 0) {
            throw new RegleMetierException("L'article, le dépôt et une quantité positive sont obligatoires");
        }
        if (!"ENTREE".equals(sens) && !"SORTIE".equals(sens)) {
            throw new RegleMetierException("Le sens du mouvement est invalide");
        }
        jdbc.update("""
                INSERT INTO stock_valorisation (id_article, cump) VALUES (?, 0)
                ON CONFLICT (id_article) DO NOTHING
                """, articleId);
        jdbc.queryForObject("SELECT id_article FROM stock_valorisation WHERE id_article = ? FOR UPDATE",
                Long.class, articleId);
        if (!inventaireAutorise) {
            Long inventaireOuvert = jdbc.query("""
                    SELECT id FROM inventaire WHERE id_depot = ?
                      AND statut IN ('OUVERT', 'COMPTE', 'RAPPROCHE') LIMIT 1
                    """, (rs, row) -> rs.getLong(1), depotId).stream().findFirst().orElse(null);
            if (inventaireOuvert != null) {
                throw new RegleMetierException("Un inventaire est en cours sur ce dépôt; le mouvement est suspendu");
            }
        }
        if ("SORTIE".equals(sens)) {
            String typeDepot = jdbc.queryForObject("SELECT type FROM depot WHERE id = ?", String.class, depotId);
            BigDecimal disponible = jdbc.queryForObject(typeDepot.equals("QUARANTAINE") ? """
                    SELECT quantite_physique FROM vue_stock_disponible
                    WHERE id_article = ? AND id_depot = ?
                    """ : """
                    SELECT quantite_disponible FROM vue_stock_disponible
                    WHERE id_article = ? AND id_depot = ?
                    """, BigDecimal.class, articleId, depotId);
            if (disponible == null || disponible.compareTo(quantite) < 0) {
                boolean negatifAutorise = jdbc.query("""
                        SELECT valeur FROM parametre_systeme WHERE code = 'STOCK_NEGATIF_AUTORISE'
                        """, (rs, row) -> rs.getString(1)).stream().findFirst()
                        .map(valeur -> "true".equalsIgnoreCase(valeur.trim()) || "1".equals(valeur.trim()))
                        .orElse(false);
                if (!negatifAutorise) {
                    throw new RegleMetierException("Stock disponible insuffisant pour cette sortie");
                }
            }
            if (lot != null && !lot.isBlank()) {
                BigDecimal quantiteLot = jdbc.queryForObject("""
                        SELECT COALESCE(sum(CASE WHEN sens = 'ENTREE' THEN quantite ELSE -quantite END), 0)
                        FROM mouvement_stock WHERE id_article = ? AND id_depot = ? AND lot = ?
                        """, BigDecimal.class, articleId, depotId, lot.trim());
                if (quantiteLot.compareTo(quantite) < 0) {
                    throw new RegleMetierException("Quantité insuffisante dans le lot sélectionné");
                }
            }
        }
        Long existe = jdbc.query("""
                SELECT id FROM article WHERE id = ? AND actif = true
                """, (rs, row) -> rs.getLong(1), articleId).stream().findFirst().orElse(null);
        if (existe == null) throw new RegleMetierException("Article introuvable ou inactif");
        if (datePeremption != null && (lot == null || lot.isBlank())) {
            throw new RegleMetierException("Un numéro de lot est obligatoire avec une date de péremption");
        }
        if (lot != null && !lot.isBlank()) {
            jdbc.update("""
                    INSERT INTO stock_lot (id_article, id_depot, numero, date_peremption)
                    VALUES (?, ?, ?, ?) ON CONFLICT (id_article, id_depot, numero)
                    DO UPDATE SET date_peremption = COALESCE(EXCLUDED.date_peremption, stock_lot.date_peremption),
                                  updated_at = now()
                    """, articleId, depotId, lot.trim(), datePeremption);
        }
        Long id = jdbc.queryForObject("""
                INSERT INTO mouvement_stock (id_article, id_depot, sens, type, quantite, cout_unitaire,
                                             document_type, document_id, ligne_id, lot, id_utilisateur,
                                             date_mouvement)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now()) RETURNING id
                """, Long.class, articleId, depotId, sens, type, quantite, cout, documentType,
                documentId, ligneId, lot == null || lot.isBlank() ? null : lot.trim(), utilisateur.getId());
        if ("ENTREE".equals(sens) && cout != null) {
            BigDecimal physique = jdbc.queryForObject("""
                    SELECT COALESCE(sum(quantite_physique), 0) FROM vue_stock_disponible WHERE id_article = ?
                    """, BigDecimal.class, articleId);
            BigDecimal cump = jdbc.queryForObject("""
                    SELECT cump FROM stock_valorisation WHERE id_article = ?
                    """, BigDecimal.class, articleId);
            BigDecimal physiqueAvantEntree = physique.subtract(quantite).max(BigDecimal.ZERO);
            BigDecimal nouveau = physiqueAvantEntree.add(quantite);
            BigDecimal valeur = physiqueAvantEntree.multiply(cump).add(quantite.multiply(cout))
                    .divide(nouveau, 2, RoundingMode.HALF_UP);
            jdbc.update("UPDATE stock_valorisation SET cump = ?, date_maj = now() WHERE id_article = ?",
                    valeur, articleId);
        }
        journal.enregistrer("MOUVEMENT_STOCK", id, type, null, sens + " " + quantite, documentType + ":" + documentId);
        return id;
    }

    private void executerOperation(Long operationId, Long articleId, Long depotId, BigDecimal quantite,
                                   BigDecimal cout, String lot, LocalDate datePeremption,
                                   String type, String sens) {
        if ("SORTIE".equals(sens) && (lot == null || lot.isBlank())) {
            BigDecimal restant = quantite;
            for (Lot lotDisponible : lots(articleId, depotId)) {
                if (restant.signum() <= 0) break;
                BigDecimal preleve = restant.min(lotDisponible.quantite());
                mouvementInterne(articleId, depotId, preleve, cout, lotDisponible.numero(),
                        lotDisponible.datePeremption(), type, sens, "OPERATION_STOCK", operationId, null, false);
                restant = restant.subtract(preleve);
            }
            if (restant.signum() > 0) {
                mouvementInterne(articleId, depotId, restant, cout, null, null,
                        type, sens, "OPERATION_STOCK", operationId, null, false);
            }
        } else {
            mouvementInterne(articleId, depotId, quantite, cout, lot, datePeremption, type,
                    sens, "OPERATION_STOCK", operationId, null, false);
        }
        jdbc.update("UPDATE operation_stock SET statut = 'EXECUTEE' WHERE id = ?", operationId);
        journal.enregistrer("OPERATION_STOCK", operationId, "EXECUTER", null,
                type + " " + quantite, "Mouvement lié à l'opération");
    }

    private BigDecimal cump(Long articleId) {
        return jdbc.query("""
                SELECT cump FROM stock_valorisation WHERE id_article = ?
                """, (rs, row) -> rs.getBigDecimal(1), articleId).stream().findFirst().orElse(BigDecimal.ZERO);
    }

    private void requireStockRole() {
        guard.requireRole("ADMIN", "RH", "DIRECTION", "FINANCE", ROLE_STOCK,
                "ACHETEUR", "PRODUCTION", "COMMERCIAL", "CAISSIER", "DIRECTEUR_FINANCIER");
    }

    private void requireApproverRole() {
        guard.requireRole("ADMIN", "RH", "DIRECTION", "FINANCE", ROLE_STOCK, "DIRECTEUR_FINANCIER");
    }

    private static String texteObligatoire(String valeur, int max, String champ) {
        if (valeur == null || valeur.isBlank() || valeur.trim().length() > max) {
            throw new RegleMetierException(champ + " est obligatoire (maximum " + max + " caractères)");
        }
        return valeur.trim();
    }

    private static String valeurParmi(String valeur, String... possibles) {
        if (valeur == null || List.of(possibles).stream().noneMatch(valeur::equals)) {
            throw new RegleMetierException("La valeur fournie est invalide");
        }
        return valeur;
    }

    private static void verifierPositifOuNull(BigDecimal valeur, String champ) {
        if (valeur != null && valeur.signum() < 0) throw new RegleMetierException(champ + " ne peut pas être négatif");
    }

    public record Article(Long id, String code, String codeBarre, String libelle, String categorie,
                          String type, String unite, BigDecimal stockMin, BigDecimal stockMax,
                          BigDecimal prixVente, BigDecimal tauxTva, boolean actif) {}
    public record ArticleForm(Long id, String code, String codeBarre, String libelle, String categorie,
                              String type, String unite, BigDecimal stockMin, BigDecimal stockMax,
                              BigDecimal prixVente, BigDecimal tauxTva) {}
    public record Depot(Long id, String code, String libelle, String type, boolean actif) {}
    public record StockLigne(Long articleId, String code, String article, String unite, Long depotId,
                             String depot, BigDecimal physique, BigDecimal reserve, BigDecimal quarantaine,
                             BigDecimal disponible, BigDecimal cump, BigDecimal stockMin) {}
    public record Mouvement(Long id, LocalDateTime date, String article, String depot, String type,
                            String sens, BigDecimal quantite, String lot, String documentType, Long documentId) {}
    public record EvolutionStock(LocalDate jour, BigDecimal quantite) {}
    public record MouvementForm(Long articleId, Long depotId, BigDecimal quantite, BigDecimal coutUnitaire,
                                String lot, LocalDate datePeremption, String type, String sens, String motif) {}
    public record TransfertForm(Long articleId, Long depotSourceId, Long depotCibleId,
                                BigDecimal quantite, String lot, String motif) {}
    public record Quarantaine(Long id, Long articleId, Long depotId, BigDecimal quantite,
                              String lot, String motif, String origine, String statut, Long demandeurId,
                              String article, String depot, Long approbateurId) {}
    public record OperationStock(Long id, String reference, String type, String motif, BigDecimal quantite,
                                 BigDecimal cout, String sens, String code, String article, String depot,
                                 String demandeur) {}
    public record Inventaire(Long id, String numero, Long depotId, String depot, LocalDateTime date,
                             String type, String statut, Long ouvertPar, Long totalLignes,
                             Long lignesComptees, BigDecimal valeurEcart) {}
    public record InventaireLigne(Long id, Long articleId, String code, String article, String unite,
                                  BigDecimal theorique, BigDecimal comptee, BigDecimal ecart,
                                  BigDecimal valeurEcart, String motif) {}
    public record Lot(Long articleId, Long depotId, String numero, LocalDate datePeremption,
                      BigDecimal quantite) {}
    private record Correction(Long ligneId, Long articleId, BigDecimal ecart, String motif, BigDecimal cump) {}
    private record InventaireValidation(Long id, Long depotId, String statut, Long ouvertPar) {}
    private record OperationStockOperation(Long id, Long articleId, Long depotId, BigDecimal quantite,
                                           BigDecimal cout, String lot, LocalDate datePeremption,
                                           String type, String sens, String statut, Long demandeurId) {}
}
