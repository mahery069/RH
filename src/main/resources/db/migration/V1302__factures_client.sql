-- ============================================================
-- MODULE 4 (Larissa) — Factures client et encaissements
-- Factures client créées depuis les livraisons (M5)
-- ============================================================

CREATE TABLE IF NOT EXISTS facture_client (
    id                  BIGSERIAL PRIMARY KEY,
    numero              VARCHAR(50)      NOT NULL UNIQUE,
    id_client           BIGINT           NOT NULL,
    id_livraison        BIGINT,
    date_facture        DATE             NOT NULL,
    date_echeance       DATE,
    montant_ht          NUMERIC(14,2)   NOT NULL,
    montant_tva         NUMERIC(14,2)   NOT NULL,
    montant_ttc         NUMERIC(14,2)   NOT NULL,
    montant_paye        NUMERIC(14,2)   NOT NULL DEFAULT 0,
    reste_a_payer       NUMERIC(14,2)   NOT NULL,
    statut              VARCHAR(20)     NOT NULL DEFAULT 'SAISIE',
    motif_blocage       TEXT,
    created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by          BIGINT
);

CREATE TABLE IF NOT EXISTS facture_client_ligne (
    id                  BIGSERIAL PRIMARY KEY,
    id_facture_client   BIGINT           NOT NULL,
    id_livraison_ligne  BIGINT,
    designation         VARCHAR(255)     NOT NULL,
    quantite            NUMERIC(14,3)    NOT NULL,
    prix_unitaire_ht    NUMERIC(14,2)    NOT NULL,
    taux_tva            NUMERIC(5,2)     NOT NULL DEFAULT 20.00,
    montant_ht          NUMERIC(14,2)    NOT NULL,
    montant_tva         NUMERIC(14,2)    NOT NULL,
    montant_ttc         NUMERIC(14,2)    NOT NULL
);

CREATE TABLE IF NOT EXISTS encaissement (
    id                  BIGSERIAL PRIMARY KEY,
    numero              VARCHAR(50)      NOT NULL UNIQUE,
    id_client           BIGINT           NOT NULL,
    date_encaissement   DATE             NOT NULL,
    montant             NUMERIC(14,2)    NOT NULL,
    mode_paiement       VARCHAR(50)      NOT NULL,
    reference_bancaire   VARCHAR(100),
    statut              VARCHAR(20)      NOT NULL DEFAULT 'SAISIE',
    created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_by          BIGINT
);

CREATE TABLE IF NOT EXISTS encaissement_affectation (
    id                  BIGSERIAL PRIMARY KEY,
    id_encaissement     BIGINT           NOT NULL,
    id_facture_client   BIGINT           NOT NULL,
    montant_affecte     NUMERIC(14,2)    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_facture_client_client ON facture_client(id_client);
CREATE INDEX IF NOT EXISTS idx_facture_client_livraison ON facture_client(id_livraison);
CREATE INDEX IF NOT EXISTS idx_facture_client_statut ON facture_client(statut);
CREATE INDEX IF NOT EXISTS idx_facture_client_echeance ON facture_client(date_echeance);

CREATE INDEX IF NOT EXISTS idx_facture_client_ligne_facture ON facture_client_ligne(id_facture_client);

CREATE INDEX IF NOT EXISTS idx_encaissement_client ON encaissement(id_client);
CREATE INDEX IF NOT EXISTS idx_encaissement_statut ON encaissement(statut);

CREATE INDEX IF NOT EXISTS idx_encaissement_affectation_encaissement ON encaissement_affectation(id_encaissement);
CREATE INDEX IF NOT EXISTS idx_encaissement_affectation_facture ON encaissement_affectation(id_facture_client);

COMMENT ON TABLE facture_client IS 'Factures client créées depuis les livraisons (M5)';
COMMENT ON COLUMN facture_client.statut IS 'SAISIE -> EMISE -> PARTIELLEMENT_PAYEE -> SOLDEE -> ANNULEE';
COMMENT ON TABLE encaissement IS 'Encaissements clients (paiements entrants)';
COMMENT ON COLUMN encaissement.mode_paiement IS 'ESPECES, CHEQUE, VIREMENT, MOBILE_MONEY';
