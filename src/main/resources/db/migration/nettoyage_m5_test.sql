-- =====================================================================
-- NETTOYAGE du jeu de donnees du module 5 uniquement.
-- psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d rh -f src/main/resources/db/migration/nettoyage_m5_test.sql
-- Les journaux et les donnees des autres modules ne sont pas modifies.
-- =====================================================================

BEGIN;

ALTER TABLE mouvement_stock DISABLE TRIGGER trg_mouvement_stock_immuable;

DELETE FROM livraison_client_ligne
WHERE id_livraison IN (
    SELECT l.id FROM livraison_client l
    JOIN commande_client c ON c.id = l.id_commande
    WHERE c.numero LIKE 'CMD-TEST-M5-%'
);

DELETE FROM livraison_client
WHERE id_commande IN (
    SELECT id FROM commande_client WHERE numero LIKE 'CMD-TEST-M5-%'
);

DELETE FROM reservation_stock
WHERE id_commande_ligne IN (
    SELECT cl.id FROM commande_client_ligne cl
    JOIN commande_client c ON c.id = cl.id_commande
    WHERE c.numero LIKE 'CMD-TEST-M5-%'
);

DELETE FROM commande_client_ligne
WHERE id_commande IN (
    SELECT id FROM commande_client WHERE numero LIKE 'CMD-TEST-M5-%'
);

DELETE FROM commande_client
WHERE numero LIKE 'CMD-TEST-M5-%';

DELETE FROM devis_ligne
WHERE id_devis IN (
    SELECT id FROM devis WHERE numero LIKE 'DEV-TEST-M5-%'
);

DELETE FROM devis
WHERE numero LIKE 'DEV-TEST-M5-%';

DELETE FROM inventaire_ligne
WHERE id_inventaire IN (
    SELECT id FROM inventaire WHERE numero LIKE 'INV-TEST-M5-%'
);

DELETE FROM inventaire
WHERE numero LIKE 'INV-TEST-M5-%';

DELETE FROM transfert_stock
WHERE id_article IN (
    SELECT id FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
);

DELETE FROM operation_stock
WHERE id_article IN (
    SELECT id FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
);

DELETE FROM quarantaine
WHERE id_article IN (
    SELECT id FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
);

DELETE FROM stock_reapprovisionnement
WHERE id_article IN (
    SELECT id FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
);

DELETE FROM mouvement_stock
WHERE document_type = 'TEST_M5'
   OR (document_type = 'OPERATION_STOCK'
       AND document_id IN (
           SELECT id FROM operation_stock
           WHERE id_article IN (
               SELECT id FROM article
               WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
           )
       ));

DELETE FROM stock_lot
WHERE id_article IN (
    SELECT id FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
);

DELETE FROM stock_valorisation
WHERE id_article IN (
    SELECT id FROM article WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001')
);

DELETE FROM client WHERE code = 'CLI-TEST-A';

DELETE FROM emplacement
WHERE id_depot IN (
    SELECT id FROM depot WHERE code IN ('MAG-01', 'PROD-01', 'QUAR-01')
);

DELETE FROM article
WHERE code IN ('FAR001', 'SUC001', 'SUC002', 'BEU001', 'CRO001');

DELETE FROM depot
WHERE code IN ('MAG-01', 'PROD-01', 'QUAR-01');

DELETE FROM utilisateur
WHERE login IN ('magasinier-m5', 'commercial-m5', 'acheteur-m5', 'caissier-m5', 'approbateur-m5');

ALTER TABLE mouvement_stock ENABLE TRIGGER trg_mouvement_stock_immuable;

COMMIT;
