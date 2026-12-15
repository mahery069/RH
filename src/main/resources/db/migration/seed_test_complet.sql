-- =====================================================================
-- Jeu de donnees complet pour tester le flux Achat-Vente-Stock (M1 à M5)
-- A executer apres les migrations Flyway :
-- psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d rh -f src/main/resources/db/migration/seed_test_complet.sql
-- Rejouable : les donnees deja presentes ne sont pas dupliquees.
-- =====================================================================

BEGIN;

-- =====================================================================
-- 1. ROLES
-- =====================================================================
INSERT INTO role(code, libelle) VALUES
    ('DEMANDEUR', 'Demandeur'),
    ('CHEF_DEPARTEMENT', 'Chef de departement'),
    ('ACHETEUR', 'Acheteur'),
    ('DIRECTION_GENERALE', 'Direction generale'),
    ('MAGASINIER', 'Magasinier'),
    ('COMMERCIAL', 'Commercial'),
    ('COMPTABLE', 'Comptable'),
    ('CHEF_COMPTABLE', 'Chef comptable'),
    ('DIRECTEUR_FINANCIER', 'Directeur financier'),
    ('CAISSIER', 'Caissier'),
    ('PRODUCTION', 'Production'),
    ('QUALITE', 'Qualite / Controle qualite')
ON CONFLICT (code) DO UPDATE SET libelle = EXCLUDED.libelle;

-- =====================================================================
-- 2. UTILISATEURS (mot de passe commun : Passw0rd!)
-- =====================================================================
INSERT INTO utilisateur(login, mot_de_passe_hash, id_role, actif, created_at, updated_at)
SELECT v.login,
       '$2b$10$1Zx.shpyGWgAIl24S1TSpeW5dGyq4OErI9hRkhJNNLZLagkfyg/V6',
       r.id,
       TRUE,
       now(), now()
FROM (VALUES
    ('demandeur-info', 'DEMANDEUR'),
    ('chef-dept', 'CHEF_DEPARTEMENT'),
    ('acheteur', 'ACHETEUR'),
    ('dg', 'DIRECTION_GENERALE'),
    ('magasinier', 'MAGASINIER'),
    ('commercial', 'COMMERCIAL'),
    ('comptable', 'COMPTABLE'),
    ('chef-comptable', 'CHEF_COMPTABLE'),
    ('df', 'DIRECTEUR_FINANCIER'),
    ('caissier', 'CAISSIER')
) AS v(login, role_code)
JOIN role r ON r.code = v.role_code
ON CONFLICT (login) DO UPDATE SET
    mot_de_passe_hash = EXCLUDED.mot_de_passe_hash,
    id_role = EXCLUDED.id_role,
    actif = TRUE,
    updated_at = now();

-- =====================================================================
-- 3. PARAMETRES SYSTEME
-- Note: Les paramètres sont déjà définis dans V1000, V2000, V1201
-- =====================================================================
-- 4. DEPOTS
-- =====================================================================
INSERT INTO depot(code, libelle, type) VALUES
    ('MAG-01', 'Magasin', 'MAGASIN'),
    ('PROD-01', 'Production', 'PRODUCTION'),
    ('QUAR-01', 'Quarantaine', 'QUARANTAINE')
ON CONFLICT (code) DO UPDATE SET
    libelle = EXCLUDED.libelle,
    type = EXCLUDED.type,
    actif = TRUE;

-- =====================================================================
-- 5. EMPLACEMENTS
-- =====================================================================
INSERT INTO emplacement(id_depot, code, libelle)
SELECT d.id, v.code, v.libelle
FROM depot d
JOIN (VALUES
    ('MAG-01', 'ZONE-A', 'Zone A'),
    ('MAG-01', 'ZONE-B', 'Zone B'),
    ('PROD-01', 'PROD-LIGNE-1', 'Ligne production 1'),
    ('QUAR-01', 'QUAR-ZONE-1', 'Zone quarantaine 1')
) AS v(depot_code, code, libelle) ON v.depot_code = d.code
ON CONFLICT (id_depot, code) DO UPDATE SET libelle = EXCLUDED.libelle, actif = TRUE;

-- =====================================================================
-- 6. ARTICLES
-- =====================================================================
INSERT INTO article(code, code_barre, libelle, categorie, type, unite,
                    stock_min, stock_max, prix_vente, taux_tva, actif)
VALUES
    -- Matières premières
    ('FAR001', '5901234123457', 'Farine T55', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 120, 300, NULL, 20, TRUE),
    ('SUC001', '5901234123458', 'Sucre blanc', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 60, 200, NULL, 20, TRUE),
    ('SUC002', '5901234123459', 'Sucre roux', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 20, 100, NULL, 20, TRUE),
    ('BEU001', '5901234123460', 'Beurre', 'Matiere premiere',
     'MATIERE_PREMIERE', 'kg', 25, 100, NULL, 20, TRUE),
    -- Produits finis
    ('CRO001', '5901234123461', 'Croissant', 'Produit fini',
     'PRODUIT_FINI', 'piece', 20, 200, 1500, 20, TRUE),
    -- Articles non matière première (informatique)
    ('SOU001', '5901234123462', 'Souris', 'Informatique',
     'FOURNITURE', 'unite', 5, 50, 10000, 20, TRUE),
    ('CLE001', '5901234123463', 'Cle USB', 'Informatique',
     'FOURNITURE', 'unite', 10, 100, 13000, 20, TRUE)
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

-- =====================================================================
-- 7. FOURNISSEURS
-- =====================================================================
INSERT INTO fournisseur(code, raison_sociale, email, telephone, adresse, est_actif, created_at, updated_at)
VALUES
    ('FOU-MIN-A', 'Minoterie A', 'contact@minoterie-a.mg',
     '0340000010', 'Antananarivo Zone Industrielle', TRUE, now(), now()),
    ('FOU-MIN-B', 'Minoterie B', 'contact@minoterie-b.mg',
     '0340000011', 'Antananarivo Zone Industrielle', TRUE, now(), now()),
    ('FOU-MIN-C', 'Minoterie C', 'contact@minoterie-c.mg',
     '0340000012', 'Antananarivo Zone Industrielle', TRUE, now(), now()),
    ('FOU-INFO-A', 'InfoTech A', 'contact@infotech-a.mg',
     '0340000020', 'Antananarivo', TRUE, now(), now()),
    ('FOU-INFO-B', 'InfoTech B', 'contact@infotech-b.mg',
     '0340000021', 'Antananarivo', TRUE, now(), now()),
    ('FOU-INFO-C', 'InfoTech C', 'contact@infotech-c.mg',
     '0340000022', 'Antananarivo', TRUE, now(), now())
ON CONFLICT DO NOTHING;

-- =====================================================================
-- 8. CLIENTS
-- =====================================================================
INSERT INTO client(code, nom, email, telephone, adresse, actif, created_at, updated_at)
VALUES
    ('CLI-TEST-A', 'Boulangerie A', 'boulangerie-a@example.com',
     '0340000001', 'Antananarivo', TRUE, now(), now()),
    ('CLI-TEST-B', 'Boulangerie B', 'boulangerie-b@example.com',
     '0340000002', 'Antananarivo', TRUE, now(), now())
ON CONFLICT (code) DO UPDATE SET
    nom = EXCLUDED.nom,
    email = EXCLUDED.email,
    telephone = EXCLUDED.telephone,
    adresse = EXCLUDED.adresse,
    actif = EXCLUDED.actif,
    updated_at = now();

-- =====================================================================
-- 9. CENTRES DE COUT ET BUDGETS
-- =====================================================================
INSERT INTO centre_cout(code, nom, actif, created_at, updated_at)
VALUES
    ('CC-INFO', 'Informatique', TRUE, now(), now()),
    ('CC-PROD', 'Production', TRUE, now(), now()),
    ('CC-ADMIN', 'Administration', TRUE, now(), now())
ON CONFLICT DO NOTHING;

-- Budgets pour l'année 2026
INSERT INTO budget(annee, montant_alloue, montant_engage, montant_consomme, id_centre_cout, actif, created_at, updated_at)
SELECT 2026, v.montant_alloue, 0, 0, cc.id, TRUE, now(), now()
FROM centre_cout cc
JOIN (VALUES
    ('CC-INFO', 1000000),
    ('CC-PROD', 5000000),
    ('CC-ADMIN', 2000000)
) AS v(code, montant_alloue) ON v.code = cc.code
ON CONFLICT DO NOTHING;

-- =====================================================================
-- 10. LOTS DE STOCK
-- =====================================================================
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

-- =====================================================================
-- 11. MOUVEMENTS DE STOCK INITIAUX
-- =====================================================================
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
    souris_id BIGINT;
    cle_usb_id BIGINT;
BEGIN
    SELECT id INTO magasinier_id FROM utilisateur WHERE login = 'magasinier';
    SELECT id INTO depot_magasin_id FROM depot WHERE code = 'MAG-01';
    SELECT id INTO depot_quarantaine_id FROM depot WHERE code = 'QUAR-01';
    SELECT id INTO farine_id FROM article WHERE code = 'FAR001';
    SELECT id INTO sucre_blanc_id FROM article WHERE code = 'SUC001';
    SELECT id INTO sucre_roux_id FROM article WHERE code = 'SUC002';
    SELECT id INTO beurre_id FROM article WHERE code = 'BEU001';
    SELECT id INTO croissant_id FROM article WHERE code = 'CRO001';
    SELECT id INTO souris_id FROM article WHERE code = 'SOU001';
    SELECT id INTO cle_usb_id FROM article WHERE code = 'CLE001';

    -- Farine : 200 kg (100 à 3000 Ar + 100 à 4000 Ar = CUMP 3500)
    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1001) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (farine_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 100, 3000,
                'TEST_COMPLET', 1001, 'LOT001', magasinier_id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1002) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (farine_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 100, 4000,
                'TEST_COMPLET', 1002, 'LOT002', magasinier_id);
    END IF;

    -- Sucre blanc : 120 kg à 1800 Ar/kg
    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1003) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_blanc_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 120, 1800,
                'TEST_COMPLET', 1003, NULL, magasinier_id);
    END IF;

    -- Beurre : 50 kg à 9000 Ar/kg
    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1004) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (beurre_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 50, 9000,
                'TEST_COMPLET', 1004, 'LOT-BEU-001', magasinier_id);
    END IF;

    -- Croissants : 100 pièces à 800 Ar/piece
    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1005) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (croissant_id, depot_magasin_id, 'ENTREE', 'AJUSTEMENT', 100, 800,
                'TEST_COMPLET', 1005, NULL, magasinier_id);
    END IF;

    -- Souris : 2 unités à 8000 Ar/unité
    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1006) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (souris_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 2, 8000,
                'TEST_COMPLET', 1006, NULL, magasinier_id);
    END IF;

    -- Clés USB : 0 unité (pas de stock initial)

    -- Sucre roux en quarantaine : 40 kg
    IF NOT EXISTS (SELECT 1 FROM mouvement_stock
                   WHERE document_type = 'TEST_COMPLET' AND document_id = 1007) THEN
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_roux_id, depot_magasin_id, 'ENTREE', 'RECEPTION', 40, 2000,
                'TEST_COMPLET', 1007, NULL, magasinier_id);
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_roux_id, depot_magasin_id, 'SORTIE', 'QUARANTAINE', 40, 2000,
                'TEST_COMPLET', 1007, NULL, magasinier_id);
        INSERT INTO mouvement_stock(id_article, id_depot, sens, type, quantite, cout_unitaire,
                                    document_type, document_id, lot, id_utilisateur)
        VALUES (sucre_roux_id, depot_quarantaine_id, 'ENTREE', 'QUARANTAINE', 40, 2000,
                'TEST_COMPLET', 1007, NULL, magasinier_id);

        INSERT INTO quarantaine(id_article, id_depot, quantite, motif, origine,
                                statut, id_demandeur)
        VALUES (sucre_roux_id, depot_quarantaine_id, 40,
                'Livraison de sucre roux au lieu du sucre blanc',
                'TEST_COMPLET', 'EN_QUARANTAINE', magasinier_id);
    END IF;
END $$;

-- =====================================================================
-- 12. VALORISATION STOCK (CUMP)
-- =====================================================================
INSERT INTO stock_valorisation(id_article, cump)
SELECT id, CASE code
    WHEN 'FAR001' THEN 3500
    WHEN 'SUC001' THEN 1800
    WHEN 'SUC002' THEN 2000
    WHEN 'BEU001' THEN 9000
    WHEN 'CRO001' THEN 800
    WHEN 'SOU001' THEN 8000
    WHEN 'CLE001' THEN 13000
END
FROM article
WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001', 'SOU001', 'CLE001')
ON CONFLICT (id_article) DO UPDATE SET
    cump = EXCLUDED.cump,
    date_maj = now();

COMMIT;

-- =====================================================================
-- VERIFICATION
-- =====================================================================
SELECT 'USERS TEST COMPLET' AS verification, count(*) AS nombre
FROM utilisateur u JOIN role r ON r.id = u.id_role
WHERE u.login IN ('demandeur-info', 'chef-dept', 'acheteur', 'dg', 'magasinier', 'commercial', 'comptable', 'chef-comptable', 'df', 'caissier');

SELECT 'ARTICLES TEST COMPLET' AS verification, count(*) AS nombre
FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001', 'SOU001', 'CLE001');

SELECT 'DEPOTS TEST COMPLET' AS verification, count(*) AS nombre
FROM depot WHERE code IN ('MAG-01', 'PROD-01', 'QUAR-01');

SELECT 'FOURNISSEURS TEST COMPLET' AS verification, count(*) AS nombre
FROM fournisseur WHERE code IN ('FOU-MIN-A', 'FOU-MIN-B', 'FOU-MIN-C', 'FOU-INFO-A', 'FOU-INFO-B', 'FOU-INFO-C');

SELECT 'CLIENTS TEST COMPLET' AS verification, count(*) AS nombre
FROM client WHERE code IN ('CLI-TEST-A', 'CLI-TEST-B');

SELECT 'CENTRES COUT TEST COMPLET' AS verification, count(*) AS nombre
FROM centre_cout WHERE code IN ('CC-INFO', 'CC-PROD', 'CC-ADMIN');

SELECT 'QUARANTAINE TEST COMPLET' AS verification, count(*) AS nombre
FROM quarantaine q JOIN article a ON a.id = q.id_article
WHERE a.code = 'SUC002' AND q.statut = 'EN_QUARANTAINE';
