package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.stock.service.StockService.Depot;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class VenteService {

    private final JdbcTemplate jdbc;
    private final AccessGuard guard;
    private final UtilisateurCourant utilisateur;
    private final StockService stockService;
    private final JournalService journal;

    @Transactional(readOnly = true)
    public List<Client> clients() {
        requireVenteRole();
        return jdbc.query("SELECT id, code, nom, email, telephone, actif FROM client ORDER BY nom",
                (rs, row) -> new Client(rs.getLong("id"), rs.getString("code"), rs.getString("nom"),
                        rs.getString("email"), rs.getString("telephone"), rs.getBoolean("actif")));
    }

    public Long creerClient(String code, String nom, String email, String telephone) {
        requireVenteRole();
        String clientCode = obligatoire(code, 50, "Le code client");
        String clientNom = obligatoire(nom, 200, "Le nom du client");
        Long id = jdbc.queryForObject("""
                INSERT INTO client (code, nom, email, telephone) VALUES (?, ?, ?, ?) RETURNING id
                """, Long.class, clientCode, clientNom, email, telephone);
        journal.enregistrer("CLIENT", id, "CREER", null, clientCode, null);
        return id;
    }

    public Long creerDevis(Long clientId, List<LigneVenteForm> lignes) {
        requireVenteRole();
        verifierLignes(lignes);
        clientActif(clientId);
        long sequence = jdbc.queryForObject("SELECT nextval('seq_devis')", Long.class);
        String numero = "DEV-" + LocalDate.now().getYear() + "-" + String.format("%05d", sequence);
        Long devisId = jdbc.queryForObject("""
                INSERT INTO devis (numero, id_client, date_validite)
                VALUES (?, ?, CURRENT_DATE + INTERVAL '30 days') RETURNING id
                """, Long.class, numero, clientId);
        for (LigneVenteForm ligne : lignes) {
            ArticleVente article = articleVente(ligne.articleId());
            jdbc.update("""
                    INSERT INTO devis_ligne (id_devis, id_article, description, quantite, prix_unitaire, taux_tva)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, devisId, article.id(), article.libelle(), ligne.quantite(), prix(ligne.prixUnitaire(), article),
                    article.tauxTva());
        }
        journal.enregistrer("DEVIS", devisId, "CREER", null, numero, null);
        return devisId;
    }

    public Long convertirDevis(Long devisId) {
        requireVenteRole();
        Devis devis = jdbc.query("""
                SELECT id, numero, id_client, statut FROM devis WHERE id = ? FOR UPDATE
                """, (rs, row) -> new Devis(rs.getLong("id"), rs.getString("numero"),
                rs.getLong("id_client"), rs.getString("statut")), devisId)
                .stream().findFirst().orElseThrow(() -> new RegleMetierException("Devis introuvable"));
        if (!"ENVOYE".equals(devis.statut()) && !"BROUILLON".equals(devis.statut())) {
            throw new RegleMetierException("Seul un devis en cours peut devenir une commande");
        }
        List<LigneCommande> lignes = jdbc.query("""
                SELECT id_article, description, quantite, prix_unitaire, taux_tva
                FROM devis_ligne WHERE id_devis = ? ORDER BY id
                """, (rs, row) -> new LigneCommande(rs.getLong("id_article"), rs.getString("description"),
                rs.getBigDecimal("quantite"), rs.getBigDecimal("prix_unitaire"), rs.getBigDecimal("taux_tva")), devisId);
        if (lignes.isEmpty()) throw new RegleMetierException("Le devis ne contient aucune ligne");
        long sequence = jdbc.queryForObject("SELECT nextval('seq_commande_client')", Long.class);
        String numero = "CMD-" + LocalDate.now().getYear() + "-" + String.format("%05d", sequence);
        Long commandeId = jdbc.queryForObject("""
                INSERT INTO commande_client (numero, id_client, id_devis, statut)
                VALUES (?, ?, ?, 'BROUILLON') RETURNING id
                """, Long.class, numero, devis.clientId(), devisId);
        for (LigneCommande ligne : lignes) {
            Long ligneId = ajouterLigneCommande(commandeId, ligne);
            reserverStock(ligneId, ligne.articleId(), ligne.quantite());
        }
        jdbc.update("UPDATE commande_client SET statut = 'CONFIRMEE', updated_at = now() WHERE id = ?", commandeId);
        jdbc.update("UPDATE devis SET statut = 'ACCEPTE', updated_at = now() WHERE id = ?", devisId);
        journal.enregistrer("DEVIS", devisId, "ACCEPTER", devis.statut(), "ACCEPTE", numero);
        journal.enregistrer("COMMANDE_CLIENT", commandeId, "CREER", null, numero,
                "Conversion du devis " + devis.numero());
        return commandeId;
    }

    public Long creerCommande(Long clientId, List<LigneVenteForm> lignes) {
        requireVenteRole();
        verifierLignes(lignes);
        clientActif(clientId);
        long sequence = jdbc.queryForObject("SELECT nextval('seq_commande_client')", Long.class);
        String numero = "CMD-" + LocalDate.now().getYear() + "-" + String.format("%05d", sequence);
        Long commandeId = jdbc.queryForObject("""
                INSERT INTO commande_client (numero, id_client, statut) VALUES (?, ?, 'BROUILLON') RETURNING id
                """, Long.class, numero, clientId);
        for (LigneVenteForm form : lignes) {
            ArticleVente article = articleVente(form.articleId());
            Long ligneId = ajouterLigneCommande(commandeId, new LigneCommande(article.id(), article.libelle(),
                    form.quantite(), prix(form.prixUnitaire(), article), article.tauxTva()));
            reserverStock(ligneId, article.id(), form.quantite());
        }
        jdbc.update("UPDATE commande_client SET statut = 'CONFIRMEE', updated_at = now() WHERE id = ?", commandeId);
        journal.enregistrer("COMMANDE_CLIENT", commandeId, "CREER", null, numero, null);
        return commandeId;
    }

    public Long livrer(Long commandeId, Long ligneId, BigDecimal quantite) {
        requireVenteRole();
        if (quantite == null || quantite.signum() <= 0) {
            throw new RegleMetierException("La quantité livrée doit être positive");
        }
        LigneCommandeSortie ligne = jdbc.query("""
                SELECT cl.id, cl.id_article, cl.quantite, c.statut
                FROM commande_client_ligne cl JOIN commande_client c ON c.id = cl.id_commande
                WHERE cl.id = ? AND cl.id_commande = ? FOR UPDATE OF cl, c
                """, (rs, row) -> new LigneCommandeSortie(rs.getLong("id"), rs.getLong("id_article"),
                rs.getBigDecimal("quantite"), rs.getString("statut")), ligneId, commandeId)
                .stream().findFirst().orElseThrow(() -> new RegleMetierException("Ligne de commande introuvable"));
        if ("ANNULEE".equals(ligne.statut())) throw new RegleMetierException("Une commande annulée ne peut pas être livrée");
        BigDecimal dejaLivree = jdbc.queryForObject("""
                SELECT COALESCE(sum(ll.quantite), 0)
                FROM livraison_client_ligne ll JOIN livraison_client l ON l.id = ll.id_livraison
                WHERE ll.id_commande_ligne = ? AND l.statut = 'VALIDEE'
                """, BigDecimal.class, ligneId);
        BigDecimal restante = ligne.quantite().subtract(dejaLivree);
        if (quantite.compareTo(restante) > 0) {
            throw new RegleMetierException("La livraison dépasse la quantité commandée restante");
        }
        List<Reservation> reservations = jdbc.query("""
                SELECT id, id_depot, quantite FROM reservation_stock
                WHERE id_commande_ligne = ? AND statut IN ('RESERVEE', 'LIVREE_PARTIELLEMENT')
                ORDER BY id FOR UPDATE
                """, (rs, row) -> new Reservation(rs.getLong("id"), rs.getLong("id_depot"),
                rs.getBigDecimal("quantite")), ligneId);
        BigDecimal quantiteReservee = reservations.stream().map(Reservation::quantite)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (quantiteReservee.compareTo(quantite) < 0) {
            throw new RegleMetierException("La quantité à livrer n'est plus réservée en stock");
        }
        long sequence = jdbc.queryForObject("SELECT nextval('seq_livraison_client')", Long.class);
        String numero = "LIV-" + LocalDate.now().getYear() + "-" + String.format("%05d", sequence);
        Long livraisonId = jdbc.queryForObject("""
                INSERT INTO livraison_client (numero, id_commande, statut)
                VALUES (?, ?, 'BROUILLON') RETURNING id
                """, Long.class, numero, commandeId);
        Long idLigneLivraison = jdbc.queryForObject("""
                INSERT INTO livraison_client_ligne (id_livraison, id_commande_ligne, id_article, quantite)
                VALUES (?, ?, ?, ?) RETURNING id
                """, Long.class, livraisonId, ligneId, ligne.articleId(), quantite);

        BigDecimal resteALivrer = quantite;
        for (Reservation reservation : reservations) {
            if (resteALivrer.signum() == 0) break;
            BigDecimal preleve = resteALivrer.min(reservation.quantite());
            BigDecimal solde = reservation.quantite().subtract(preleve);
            jdbc.update("""
                    UPDATE reservation_stock SET quantite = ?, statut = ?, updated_at = now() WHERE id = ?
                    """, solde, solde.signum() == 0 ? "CONSOMMEE" : "LIVREE_PARTIELLEMENT", reservation.id());
            stockService.sortirPourLivraison(ligne.articleId(), reservation.depotId(), preleve,
                    livraisonId, idLigneLivraison);
            resteALivrer = resteALivrer.subtract(preleve);
        }
        jdbc.update("UPDATE livraison_client SET statut = 'VALIDEE', updated_at = now() WHERE id = ?", livraisonId);
        Boolean resteADelivrer = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM commande_client_ligne cl
                    WHERE cl.id_commande = ?
                      AND cl.quantite > COALESCE((
                          SELECT sum(ll.quantite) FROM livraison_client_ligne ll
                          JOIN livraison_client liv ON liv.id = ll.id_livraison
                          WHERE ll.id_commande_ligne = cl.id AND liv.statut = 'VALIDEE'
                      ), 0)
                )
                """, Boolean.class, commandeId);
        jdbc.update("UPDATE commande_client SET statut = ?, updated_at = now() WHERE id = ?",
                Boolean.TRUE.equals(resteADelivrer) ? "PARTIELLEMENT_LIVREE" : "LIVREE", commandeId);
        journal.enregistrer("LIVRAISON_CLIENT", livraisonId, "VALIDER", "BROUILLON", "VALIDEE", numero);
        return livraisonId;
    }

    @Transactional(readOnly = true)
    public List<Devis> devis() {
        requireVenteRole();
        return jdbc.query("""
                SELECT d.id, d.numero, d.id_client, c.nom AS client, d.date_devis, d.date_validite, d.statut,
                       COALESCE(sum(dl.quantite * dl.prix_unitaire * (1 + dl.taux_tva / 100)), 0) AS total
                FROM devis d JOIN client c ON c.id = d.id_client
                LEFT JOIN devis_ligne dl ON dl.id_devis = d.id
                GROUP BY d.id, c.nom ORDER BY d.date_devis DESC, d.id DESC
                """, (rs, row) -> new Devis(rs.getLong("id"), rs.getString("numero"),
                rs.getLong("id_client"), rs.getString("client"), rs.getDate("date_devis").toLocalDate(),
                rs.getDate("date_validite") == null ? null : rs.getDate("date_validite").toLocalDate(),
                rs.getString("statut"), rs.getBigDecimal("total")));
    }

    @Transactional(readOnly = true)
    public List<Commande> commandes() {
        requireVenteRole();
        return jdbc.query("""
                SELECT c.id, c.numero, c.id_client, cl.nom AS client, c.date_commande, c.statut,
                       COALESCE(sum(l.quantite * l.prix_unitaire * (1 + l.taux_tva / 100)), 0) AS total,
                       COALESCE((SELECT sum(ll.quantite) FROM livraison_client_ligne ll
                                 JOIN livraison_client lc ON lc.id = ll.id_livraison
                                 JOIN commande_client_ligne l2 ON l2.id = ll.id_commande_ligne
                                 WHERE l2.id_commande = c.id AND lc.statut = 'VALIDEE'), 0) AS qte_livree
                FROM commande_client c JOIN client cl ON cl.id = c.id_client
                LEFT JOIN commande_client_ligne l ON l.id_commande = c.id
                GROUP BY c.id, cl.nom ORDER BY c.date_commande DESC, c.id DESC
                """, (rs, row) -> new Commande(rs.getLong("id"), rs.getString("numero"),
                rs.getLong("id_client"), rs.getString("client"), rs.getDate("date_commande").toLocalDate(),
                rs.getString("statut"), rs.getBigDecimal("total"), rs.getBigDecimal("qte_livree")));
    }

    @Transactional(readOnly = true)
    public List<LigneCommandeDetail> lignesCommande(Long commandeId) {
        requireVenteRole();
        return jdbc.query("""
                SELECT cl.id, cl.id_article, a.code, cl.description, cl.quantite, cl.prix_unitaire, cl.taux_tva,
                       COALESCE(sum(CASE WHEN r.statut IN ('RESERVEE', 'LIVREE_PARTIELLEMENT') THEN r.quantite ELSE 0 END), 0) AS reservee,
                       cl.quantite - COALESCE((SELECT sum(ll.quantite) FROM livraison_client_ligne ll
                           JOIN livraison_client liv ON liv.id = ll.id_livraison
                           WHERE ll.id_commande_ligne = cl.id AND liv.statut = 'VALIDEE'), 0) AS restante
                FROM commande_client_ligne cl JOIN article a ON a.id = cl.id_article
                LEFT JOIN reservation_stock r ON r.id_commande_ligne = cl.id
                WHERE cl.id_commande = ? GROUP BY cl.id, a.code ORDER BY cl.id
                """, (rs, row) -> new LigneCommandeDetail(rs.getLong("id"), rs.getLong("id_article"),
                rs.getString("code"), rs.getString("description"), rs.getBigDecimal("quantite"),
                rs.getBigDecimal("prix_unitaire"), rs.getBigDecimal("taux_tva"),
                rs.getBigDecimal("reservee"), rs.getBigDecimal("restante")), commandeId);
    }

    @Transactional(readOnly = true)
    public List<Livraison> livraisons() {
        requireVenteRole();
        return jdbc.query("""
                SELECT l.id, l.numero, l.id_commande, c.numero AS commande, cl.nom AS client,
                       l.date_livraison, l.statut, COALESCE(sum(ll.quantite), 0) AS quantite
                FROM livraison_client l JOIN commande_client c ON c.id = l.id_commande
                JOIN client cl ON cl.id = c.id_client
                LEFT JOIN livraison_client_ligne ll ON ll.id_livraison = l.id
                GROUP BY l.id, c.numero, cl.nom ORDER BY l.date_livraison DESC, l.id DESC
                """, (rs, row) -> new Livraison(rs.getLong("id"), rs.getString("numero"),
                rs.getLong("id_commande"), rs.getString("commande"), rs.getString("client"),
                rs.getTimestamp("date_livraison").toLocalDateTime(), rs.getString("statut"),
                rs.getBigDecimal("quantite")));
    }

    private void reserverStock(Long ligneId, Long articleId, BigDecimal quantite) {
        jdbc.update("""
                INSERT INTO stock_valorisation (id_article, cump) VALUES (?, 0)
                ON CONFLICT (id_article) DO NOTHING
                """, articleId);
        jdbc.queryForObject("SELECT id_article FROM stock_valorisation WHERE id_article = ? FOR UPDATE",
                Long.class, articleId);
        List<Depot> depots = jdbc.query("""
                SELECT d.id, d.code, d.libelle, d.type, d.actif
                FROM vue_stock_disponible v JOIN depot d ON d.id = v.id_depot
                WHERE v.id_article = ? AND d.actif = true AND d.type <> 'QUARANTAINE'
                ORDER BY d.id
                """, (rs, row) -> new Depot(rs.getLong("id"), rs.getString("code"),
                rs.getString("libelle"), rs.getString("type"), rs.getBoolean("actif")), articleId);
        BigDecimal reste = quantite;
        for (Depot depot : depots) {
            BigDecimal disponible = jdbc.queryForObject("""
                    SELECT quantite_disponible FROM vue_stock_disponible
                    WHERE id_article = ? AND id_depot = ?
                    """, BigDecimal.class, articleId, depot.id());
            if (disponible == null || disponible.signum() <= 0) continue;
            BigDecimal aReserver = disponible.min(reste);
            jdbc.update("""
                    INSERT INTO reservation_stock (id_commande_ligne, id_article, id_depot, quantite)
                    VALUES (?, ?, ?, ?)
                    """, ligneId, articleId, depot.id(), aReserver);
            reste = reste.subtract(aReserver);
            if (reste.signum() <= 0) break;
        }
        if (reste.signum() > 0) {
            throw new RegleMetierException("Stock disponible insuffisant pour réserver toute la commande");
        }
    }

    private Long ajouterLigneCommande(Long commandeId, LigneCommande ligne) {
        return jdbc.queryForObject("""
                INSERT INTO commande_client_ligne (id_commande, id_article, description, quantite, prix_unitaire, taux_tva)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, commandeId, ligne.articleId(), ligne.description(),
                ligne.quantite(), ligne.prixUnitaire(), ligne.tauxTva());
    }

    private ArticleVente articleVente(Long id) {
        return jdbc.query("""
                SELECT id, libelle, type, prix_vente, taux_tva, actif FROM article WHERE id = ?
                """, (rs, row) -> new ArticleVente(rs.getLong("id"), rs.getString("libelle"),
                rs.getString("type"), rs.getBigDecimal("prix_vente"), rs.getBigDecimal("taux_tva"),
                rs.getBoolean("actif")), id).stream().findFirst()
                .filter(ArticleVente::actif)
                .filter(article -> "PRODUIT_FINI".equals(article.type()))
                .orElseThrow(() -> new RegleMetierException("L'article de vente doit être un produit fini actif"));
    }

    private void clientActif(Long clientId) {
        Boolean actif = jdbc.query("""
                SELECT actif FROM client WHERE id = ?
                """, (rs, row) -> rs.getBoolean(1), clientId).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Client introuvable"));
        if (!actif) throw new RegleMetierException("Ce client est inactif");
    }

    private static BigDecimal prix(BigDecimal prixDemande, ArticleVente article) {
        BigDecimal prix = prixDemande == null ? article.prixVente() : prixDemande;
        if (prix == null || prix.signum() < 0) {
            throw new RegleMetierException("Un prix de vente valide est obligatoire");
        }
        return prix;
    }

    private static void verifierLignes(List<LigneVenteForm> lignes) {
        if (lignes == null || lignes.isEmpty()) throw new RegleMetierException("Ajoutez au moins un article");
        for (LigneVenteForm ligne : lignes) {
            if (ligne.articleId() == null || ligne.quantite() == null || ligne.quantite().signum() <= 0) {
                throw new RegleMetierException("Chaque ligne doit avoir un article et une quantité positive");
            }
        }
    }

    private static String obligatoire(String valeur, int max, String champ) {
        if (valeur == null || valeur.isBlank() || valeur.trim().length() > max) {
            throw new RegleMetierException(champ + " est obligatoire (maximum " + max + " caractères)");
        }
        return valeur.trim();
    }

    private void requireVenteRole() {
        guard.requireRole("ADMIN", "RH", "DIRECTION", "FINANCE", "MAGASINIER", "COMMERCIAL", "CAISSIER");
    }

    public record Client(Long id, String code, String nom, String email, String telephone, boolean actif) {}
    public record LigneVenteForm(Long articleId, BigDecimal quantite, BigDecimal prixUnitaire) {}
    public record Devis(Long id, String numero, Long clientId, String client, LocalDate date,
                        LocalDate validite, String statut, BigDecimal total) {
        public Devis(Long id, String numero, Long clientId, String statut) {
            this(id, numero, clientId, null, null, null, statut, BigDecimal.ZERO);
        }
    }
    public record Commande(Long id, String numero, Long clientId, String client, LocalDate date,
                           String statut, BigDecimal total, BigDecimal quantiteLivree) {}
    public record LigneCommandeDetail(Long id, Long articleId, String code, String article,
                                      BigDecimal quantite, BigDecimal prix, BigDecimal tauxTva,
                                      BigDecimal reservee, BigDecimal restante) {}
    public record Livraison(Long id, String numero, Long commandeId, String commande, String client,
                            java.time.LocalDateTime date, String statut, BigDecimal quantite) {}
    private record ArticleVente(Long id, String libelle, String type, BigDecimal prixVente,
                                BigDecimal tauxTva, boolean actif) {}
    private record LigneCommande(Long articleId, String description, BigDecimal quantite,
                                 BigDecimal prixUnitaire, BigDecimal tauxTva) {}
    private record LigneCommandeSortie(Long id, Long articleId, BigDecimal quantite, String statut) {}
    private record Reservation(Long id, Long depotId, BigDecimal quantite) {}
}
