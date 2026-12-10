-- ============================================================
-- MODULE 4 (Larissa) — Complément finance / rapprochement / paiements
-- Tables facture / ligne_facture / paiement existent déjà via JPA (finance + achat).
-- On ajoute uniquement ce qui manque pour le 3-way match et les exceptions.
-- ============================================================

-- Exception de rapprochement (Finance autorise un écart motivé)
CREATE TABLE IF NOT EXISTS exception_rapprochement (
    id                  BIGSERIAL PRIMARY KEY,
    id_facture          BIGINT       NOT NULL,
    id_ligne_facture    BIGINT,
    type_exception      VARCHAR(50),
    motif               TEXT         NOT NULL,
    id_autorise_par     BIGINT       NOT NULL,
    date_autorisation   TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_exc_rappro_facture ON exception_rapprochement(id_facture);

-- Colonnes utiles sur facture si absentes (idempotent)
ALTER TABLE facture ADD COLUMN IF NOT EXISTS montant_paye NUMERIC(14,2) DEFAULT 0;
ALTER TABLE facture ADD COLUMN IF NOT EXISTS motif_blocage TEXT;
ALTER TABLE facture ADD COLUMN IF NOT EXISTS date_echeance DATE;
ALTER TABLE facture ADD COLUMN IF NOT EXISTS date_reception DATE;
ALTER TABLE facture ADD COLUMN IF NOT EXISTS numero_facture_fournisseur VARCHAR(50);

-- Enrichissement ligne_facture pour le match
ALTER TABLE ligne_facture ADD COLUMN IF NOT EXISTS id_ligne_bon_commande BIGINT;
ALTER TABLE ligne_facture ADD COLUMN IF NOT EXISTS id_ligne_bon_reception BIGINT;
ALTER TABLE ligne_facture ADD COLUMN IF NOT EXISTS resultat_match VARCHAR(30);
ALTER TABLE ligne_facture ADD COLUMN IF NOT EXISTS quantite NUMERIC(14,3);
-- Si quantite Integer existait déjà, on garde; le service gère les deux

-- Index échéancier
CREATE INDEX IF NOT EXISTS idx_facture_echeance ON facture(date_echeance);
CREATE INDEX IF NOT EXISTS idx_facture_statut ON facture(statut);

-- Paramètres M4
INSERT INTO parametre_systeme (code, valeur, type_valeur, description, created_at, updated_at)
SELECT 'TOLERANCE_PRIX_PCT', '2', 'DECIMAL', 'Tolérance écart prix % (rapprochement 3 pièces)', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM parametre_systeme WHERE code = 'TOLERANCE_PRIX_PCT');

INSERT INTO parametre_systeme (code, valeur, type_valeur, description, created_at, updated_at)
SELECT 'TOLERANCE_QTE_PCT', '0', 'DECIMAL', 'Tolérance écart quantité % (0 = strict)', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM parametre_systeme WHERE code = 'TOLERANCE_QTE_PCT');

INSERT INTO parametre_systeme (code, valeur, type_valeur, description, created_at, updated_at)
SELECT 'RELANCE_CLIENT_J', '7,15,30', 'TEXT', 'Jours de relance clients', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM parametre_systeme WHERE code = 'RELANCE_CLIENT_J');

INSERT INTO parametre_systeme (code, valeur, type_valeur, description, created_at, updated_at)
SELECT 'HORIZON_TRESORERIE_J', '60', 'INTEGER', 'Horizon prévision trésorerie (jours)', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM parametre_systeme WHERE code = 'HORIZON_TRESORERIE_J');
