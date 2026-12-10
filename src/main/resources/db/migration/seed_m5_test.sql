-- =====================================================================
-- Jeu de donnees complet pour tester le module 5.
-- A executer apres les migrations Flyway :
-- psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d rh -f src/main/resources/db/migration/seed_m5_test.sql
-- Rejouable : les donnees deja presentes ne sont pas dupliquees.
-- =====================================================================

BEGIN;

INSERT INTO role(code, libelle) VALUES
    ('MAGASINIER', 'Magasinier'),
    ('COMMERCIAL', 'Commercial'),
    ('CAISSIER', 'Caissier'),
    ('ACHETEUR', 'Acheteur'),
    ('DIRECTEUR_FINANCIER', 'Directeur financier')
ON CONFLICT (code) DO UPDATE SET libelle = EXCLUDED.libelle;

-- Mot de passe commun : Passw0rd!
INSERT INTO utilisateur(login, mot_de_passe_hash, id_role, actif, created_at, updated_at)
SELECT v.login,
       '$2b$10$1Zx.shpyGWgAIl24S1TSpeW5dGyq4OErI9hRkhJNNLZLagkfyg/V6',
       r.id,
       TRUE
       , now(), now()
FROM (VALUES
    ('magasinier-m5', 'MAGASINIER'),
    ('commercial-m5', 'COMMERCIAL'),
    ('acheteur-m5', 'ACHETEUR'),
    ('caissier-m5', 'CAISSIER'),
    ('approbateur-m5', 'DIRECTEUR_FINANCIER')
) AS v(login, role_code)
JOIN role r ON r.code = v.role_code
ON CONFLICT (login) DO UPDATE SET
    mot_de_passe_hash = EXCLUDED.mot_de_passe_hash,
    id_role = EXCLUDED.id_role,
    actif = TRUE,
    updated_at = now();

INSERT INTO depot(code, libelle, type) VALUES
    ('MAG-01', 'Magasin', 'MAGASIN'),
    ('PROD-01', 'Production', 'PRODUCTION'),
    ('QUAR-01', 'Quarantaine', 'QUARANTAINE')
ON CONFLICT (code) DO UPDATE SET
    libelle = EXCLUDED.libelle,
    type = EXCLUDED.type,
    actif = TRUE;

INSERT INTO emplacement(id_depot, code, libelle)
SELECT d.id, v.code, v.libelle
FROM depot d
JOIN (VALUES
    ('MAG-01', 'ZONE-A', 'Zone A'),
    ('MAG-01', 'ZONE-B', 'Zone B'),
    ('PROD-01', 'PROD-LIGNE-1', 'Ligne production 1')
) AS v(depot_code, code, libelle) ON v.depot_code = d.code
ON CONFLICT (id_depot, code) DO UPDATE SET libelle = EXCLUDED.libelle, actif = TRUE;

INSERT INTO article(code, code_barre, libelle, categorie, type, unite,
                    stock_min, stock_max, prix_vente, taux_tva, actif)
VALUES
    ('FAR001', '5901234123457', 'Farine T55', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 120, 300, NULL, 20, TRUE),
    ('SUC001', '5901234123458', 'Sucre blanc', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 60, 200, NULL, 20, TRUE),
    ('SUC002', '5901234123459', 'Sucre roux', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 20, 100, NULL, 20, TRUE),
    ('BEU001', '5901234123460', 'Beurre', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 25, 100, NULL, 20, TRUE),
    ('CRO001', '5901234123461', 'Croissant', 'Produit fini',
     'PRODUIT_FINI', 'piece', 20, 200, 1500, 20, TRUE)
ON CONFLICT (code) DO UPDATE SET
    code_barre = EXCLUDED.code_barre,
    libelle = EXCLUDED.libelle,
    categorie = EXCLUDED.categorie,
    type = EXCLUDED.type,
    unite = EXCLUDED.unite,
    stock_min = EXCLUDED.stock_min,
    stock_max = EXCLUDED.stock_max,
    prix_vente = EXCLUDED.prix_vente,
    taux_tva = EXCLUDED.taux_tva,
    actif = TRUE;

INSERT INTO client(code, nom, email, telephone, adresse, actif)
VALUES ('CLI-TEST-A', 'Boulangerie A', 'boulangerie-a@example.com',
        '0340000001', 'Antananarivo', TRUE)
ON CONFLICT (code) DO UPDATE SET
    nom = EXCLUDED.nom,
    email = EXCLUDED.email,
    telephone = EXCLUDED.telephone,
    adresse = EXCLUDED.adresse,
    actif = TRUE;

INSERT INTO stock_lot(id_article, id_depot, numero, date_peremption)
SELECT a.id, d.id, v.numero, v.date_peremption
FROM (VALUES
    ('FAR001', 'MAG-01', 'LOT001', DATE '2026-12-15'),
    ('FAR001', 'MAG-01', 'LOT002', DATE '2026-12-20'),
    ('BEU001', 'MAG-01', 'LOT-BEU-001', DATE '2026-12-31')
) AS v(article_code, depot_code, numero, date_peremption)
JOIN article a ON a.code = v.article_code
JOIN depot d ON d.code = v.depot_code
ON CONFLICT (id_article, id_depot, numero) DO UPDATE SET
    date_peremption = EXCLUDED.date_peremption,
    updated_at = now();

-- Mouvements initiaux, marques TEST_M5 pour rendre le script rejouable.
DO $$
DECLARE
    magasinier_id BIGINT;
    depot_magasin_id BIGINT;
    depot_quarantaine_id BIGINT;
    farine_id BIGINT;
    sucre_blanc_id BIGINT;
    sucre_roux_id BIGINT;
    beurre_id BIGINT;
    croissant_id BIGINT;
BEGIN
    SELECT id INTO magasinier_id FROM utilisateur WHERE login = 'magasinier-m5';
    SELECT id INTO depot_magasin_id FROM depot WHERE code = 'MAG-01';
    SELECT id INTO depot_quarantaine_id FROM depot WHERE code = 'QUAR-01';
    SELECT id INTO farine_id FROM article WHERE code = 'FAR001';
    SELECT id INTO sucre_blanc_id FROM article WHERE code = 'SUC001';
    SELECT id INTO sucre_roux_id FROM article WHERE code = 'SUC002';
    SELECT id INTO beurre_id FROM article WHERE code = 'BEU001';
    SELECT id INTO croissant_id FROM article WHERE code = 'CRO001';

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_M5' AND document_id = 1001) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (farine_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 100, 3000,
                'TEST_M5', 1001, 'LOT001', magasinier_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_M5' AND document_id = 1002) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (farine_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 100, 4000,
                'TEST_M5', 1002, 'LOT002', magasinier_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_M5' AND document_id = 1003) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_blanc_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 120, 1800,
                'TEST_M5', 1003, NULL, magasinier_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_M5' AND document_id = 1004) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (beurre_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 50, 9000,
                'TEST_M5', 1004, 'LOT-BEU-001', magasinier_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_M5' AND document_id = 1005) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (croissant_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 100, 800,
                'TEST_M5', 1005, NULL, magasinier_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_M5' AND document_id = 1006) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_roux_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 40, 2000,
                'TEST_M5', 1006, NULL, magasinier_id);
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_roux_id, depot_magasin_id, 'SORTIE', 'QUARANTAINE', 40, 2000,
                'TEST_M5', 1006, NULL, magasinier_id);
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_roux_id, depot_quarantaine_id, 'ENTREE', 'QUARANTAINE', 40, 2000,
                'TEST_M5', 1006, NULL, magasinier_id);

        INSERT INTO quarantaine(id_article, id_depot, quantite, motif, origine,
                                statut, id_demandeur)
        VALUES (sucre_roux_id, depot_quarantaine_id, 40,
                'Livraison de sucre roux au lieu du sucre blanc',
                'TEST_M5', 'EN_QUARANTAINE', magasinier_id);
    END IF;
END $$;

INSERT INTO stock_valorisation(id_article, cump)
SELECT id, CASE code
    WHEN 'FAR001' THEN 3500
    WHEN 'SUC001' THEN 1800
    WHEN 'SUC002' THEN 2000
    WHEN 'BEU001' THEN 9000
    WHEN 'CRO001' THEN 800
END
FROM article
WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
ON CONFLICT (id_article) DO UPDATE SET
    cump = EXCLUDED.cump,
    date_maj = now();

COMMIT;

SELECT 'USERS M5' AS verification, count(*) AS nombre
FROM utilisateur u JOIN role r ON r.id = u.id_role
WHERE u.login IN ('magasinier-m5', 'commercial-m5', 'acheteur-m5', 'caissier-m5', 'approbateur-m5');

SELECT 'ARTICLES M5' AS verification, count(*) AS nombre
FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001');

SELECT 'DEPOTS M5' AS verification, count(*) AS nombre
FROM depot WHERE code IN ('MAG-01', 'PROD-01', 'QUAR-01');

SELECT 'QUARANTAINE TEST' AS verification, count(*) AS nombre
FROM quarantaine q JOIN article a ON a.id = q.id_article
WHERE a.code = 'SUC002' AND q.statut = 'EN_QUARANTAINE';

