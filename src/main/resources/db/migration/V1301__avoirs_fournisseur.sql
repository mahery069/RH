-- ============================================================
-- MODULE 4 (Larissa) — Avoirs fournisseur
-- Avoirs suite à retour ou réclamation, imputés sur les factures suivantes
-- ============================================================

CREATE TABLE IF NOT EXISTS avoir_fournisseur (
    id                  BIGSERIAL PRIMARY KEY,
    numero              VARCHAR(50)      NOT NULL UNIQUE,
    id_fournisseur      BIGINT           NOT NULL,
    id_bon_retour       BIGINT,
    id_reclamation      BIGINT,
    montant_ht          NUMERIC(14,2)   NOT NULL,
    taux_tva            NUMERIC(5,2)     NOT NULL DEFAULT 20.00,
    montant_tva         NUMERIC(14,2)   NOT NULL,
    montant_ttc         NUMERIC(14,2)   NOT NULL,
    statut              VARCHAR(20)     NOT NULL DEFAULT 'SAISIE',
    motif               TEXT,
    id_facture_imputee  BIGINT,
    created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by          BIGINT
);

CREATE INDEX IF NOT EXISTS idx_avoir_fournisseur ON avoir_fournisseur(id_fournisseur);
CREATE INDEX IF NOT EXISTS idx_avoir_bc_retour ON avoir_fournisseur(id_bon_retour);
CREATE INDEX IF NOT EXISTS idx_avoir_reclamation ON avoir_fournisseur(id_reclamation);
CREATE INDEX IF NOT EXISTS idx_avoir_facture_imputee ON avoir_fournisseur(id_facture_imputee);
CREATE INDEX IF NOT EXISTS idx_avoir_statut ON avoir_fournisseur(statut);

COMMENT ON TABLE avoir_fournisseur IS 'Avoirs fournisseur suite à retour ou réclamation';
COMMENT ON COLUMN avoir_fournisseur.statut IS 'SAISIE -> IMPUTE -> ANNULE';
