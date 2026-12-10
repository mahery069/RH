-- MODULE 3 : Réception, reliquats, retours et réclamations
-- Plage Flyway : V1200–V1299
-- Dépendances : bon_commande (M2 V1100), depot (M5 V1400), utilisateur/role (M0), document (M0), journal_mouvement (M0)

-- Paramètres spécifiques Module 3
INSERT INTO parametre_systeme(code, valeur, type_valeur, description) VALUES
 ('ACCEPTER_SURPLUS', 'true', 'TEXT', 'Autoriser le surplus à la réception (payé plus tard / renégocié)'),
 ('SURPLUS_MAX_PCT', '50', 'INTEGER', 'Pourcentage maximum de surplus accepté par rapport à la quantité commandée'),
 ('RELANCE_RETARD_LIVRAISON_J', '2', 'INTEGER', 'Jours de retard avant relance automatique fournisseur')
ON CONFLICT (code) DO NOTHING;

-- Table bon_livraison (BL fournisseur à l'arrivée)
CREATE TABLE bon_livraison (
    id                       BIGSERIAL PRIMARY KEY,
    numero_bl_fournisseur    VARCHAR(60)  NOT NULL,
    id_bc                    BIGINT       NOT NULL,
    id_fournisseur           BIGINT       NOT NULL,
    date_livraison           DATE         NOT NULL,
    livreur_nom              VARCHAR(150),
    id_signature_livreur     BIGINT REFERENCES document(id),
    statut                   VARCHAR(30)  NOT NULL DEFAULT 'SAISI',
    created_at               TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at               TIMESTAMP    NOT NULL DEFAULT now(),
    created_by               BIGINT REFERENCES utilisateur(id),
    updated_by               BIGINT REFERENCES utilisateur(id),
    CONSTRAINT ck_bl_statut CHECK (statut IN ('SAISI','BR_CREE','ANNULE'))
);

CREATE INDEX idx_bl_bc ON bon_livraison(id_bc);
CREATE INDEX idx_bl_fournisseur ON bon_livraison(id_fournisseur);
CREATE INDEX idx_bl_statut ON bon_livraison(statut);

-- Table bon_livraison_ligne
CREATE TABLE bon_livraison_ligne (
    id          BIGSERIAL PRIMARY KEY,
    id_bl       BIGINT NOT NULL REFERENCES bon_livraison(id) ON DELETE CASCADE,
    id_bc_ligne BIGINT NOT NULL,
    qte_livree  NUMERIC(14,3) NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT ck_bl_ligne_qte CHECK (qte_livree >= 0)
);

CREATE INDEX idx_bl_ligne_bl ON bon_livraison_ligne(id_bl);
CREATE INDEX idx_bl_ligne_bc_ligne ON bon_livraison_ligne(id_bc_ligne);

-- Table bon_reception (BR = validation qualité/quantité du magasinier)
CREATE TABLE bon_reception (
    id               BIGSERIAL PRIMARY KEY,
    numero           VARCHAR(30)  NOT NULL UNIQUE,
    id_bl            BIGINT       NOT NULL REFERENCES bon_livraison(id),
    id_bc            BIGINT       NOT NULL,
    id_depot         BIGINT       NOT NULL,
    date_reception   DATE         NOT NULL DEFAULT CURRENT_DATE,
    id_receptionnaire BIGINT      NOT NULL REFERENCES utilisateur(id),
    statut           VARCHAR(30)  NOT NULL DEFAULT 'BROUILLON',
    created_at       TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP    NOT NULL DEFAULT now(),
    created_by       BIGINT REFERENCES utilisateur(id),
    updated_by       BIGINT REFERENCES utilisateur(id),
    CONSTRAINT ck_br_statut CHECK (statut IN ('BROUILLON','VALIDE','ANNULE'))
);

CREATE INDEX idx_br_bl ON bon_reception(id_bl);
CREATE INDEX idx_br_bc ON bon_reception(id_bc);
CREATE INDEX idx_br_depot ON bon_reception(id_depot);
CREATE INDEX idx_br_statut ON bon_reception(statut);
CREATE INDEX idx_br_numero ON bon_reception(numero);

-- Table bon_reception_ligne (détail quantités acceptées/refusées/quarantaine/surplus)
CREATE TABLE bon_reception_ligne (
    id                  BIGSERIAL PRIMARY KEY,
    id_br               BIGINT       NOT NULL REFERENCES bon_reception(id) ON DELETE CASCADE,
    id_bc_ligne         BIGINT       NOT NULL,
    qte_livree          NUMERIC(14,3) NOT NULL,
    qte_acceptee        NUMERIC(14,3) NOT NULL DEFAULT 0,
    qte_refusee         NUMERIC(14,3) NOT NULL DEFAULT 0,
    qte_quarantaine     NUMERIC(14,3) NOT NULL DEFAULT 0,
    qte_surplus         NUMERIC(14,3) NOT NULL DEFAULT 0,
    motif_ecart         TEXT,
    lot                 VARCHAR(60),
    date_peremption     DATE,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_brl_qtes_positives CHECK (
        qte_livree >= 0 AND qte_acceptee >= 0 AND qte_refusee >= 0
        AND qte_quarantaine >= 0 AND qte_surplus >= 0
    ),
    CONSTRAINT ck_brl_somme_qtes CHECK (
        qte_livree = qte_acceptee + qte_refusee + qte_quarantaine + qte_surplus
    )
);

CREATE INDEX idx_brl_br ON bon_reception_ligne(id_br);
CREATE INDEX idx_brl_bc_ligne ON bon_reception_ligne(id_bc_ligne);

-- Table bon_retour (produits non recevables remis au livreur)
CREATE TABLE bon_retour (
    id              BIGSERIAL PRIMARY KEY,
    numero          VARCHAR(30)  NOT NULL UNIQUE,
    id_br           BIGINT       NOT NULL REFERENCES bon_reception(id),
    id_fournisseur  BIGINT       NOT NULL,
    date_retour     DATE         NOT NULL DEFAULT CURRENT_DATE,
    motif           VARCHAR(30)  NOT NULL,
    statut          VARCHAR(30)  NOT NULL DEFAULT 'BROUILLON',
    avoir_attendu   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    created_by      BIGINT REFERENCES utilisateur(id),
    updated_by      BIGINT REFERENCES utilisateur(id),
    CONSTRAINT ck_retour_statut CHECK (statut IN ('BROUILLON','VALIDE','ANNULE')),
    CONSTRAINT ck_retour_motif CHECK (motif IN ('MAUVAIS_ETAT','NON_CONFORME','SURPLUS','AUTRE'))
);

CREATE INDEX idx_retour_br ON bon_retour(id_br);
CREATE INDEX idx_retour_fournisseur ON bon_retour(id_fournisseur);
CREATE INDEX idx_retour_statut ON bon_retour(statut);

-- Table bon_retour_ligne
CREATE TABLE bon_retour_ligne (
    id               BIGSERIAL PRIMARY KEY,
    id_bon_retour    BIGINT       NOT NULL REFERENCES bon_retour(id) ON DELETE CASCADE,
    id_bc_ligne      BIGINT       NOT NULL,
    quantite         NUMERIC(14,3) NOT NULL,
    motif            VARCHAR(30)  NOT NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_retour_ligne_qte CHECK (quantite > 0),
    CONSTRAINT ck_retour_ligne_motif CHECK (motif IN ('MAUVAIS_ETAT','NON_CONFORME','SURPLUS','AUTRE'))
);

CREATE INDEX idx_retour_ligne_retour ON bon_retour_ligne(id_bon_retour);
CREATE INDEX idx_retour_ligne_bc_ligne ON bon_retour_ligne(id_bc_ligne);

-- Table réclamation (après usage, sur ligne BC déjà reçue)
CREATE TABLE reclamation (
    id                     BIGSERIAL PRIMARY KEY,
    numero                 VARCHAR(30)  NOT NULL UNIQUE,
    id_bc                  BIGINT       NOT NULL,
    id_bc_ligne            BIGINT       NOT NULL,
    type                   VARCHAR(30)  NOT NULL,
    description            TEXT         NOT NULL,
    quantite_concernee     NUMERIC(14,3) NOT NULL,
    date_reclamation       DATE         NOT NULL DEFAULT CURRENT_DATE,
    statut                 VARCHAR(30)  NOT NULL DEFAULT 'OUVERTE',
    reponse_fournisseur    TEXT,
    id_photos              BIGINT REFERENCES document(id),
    id_reclamation_par     BIGINT NOT NULL REFERENCES utilisateur(id),
    created_at             TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at             TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_reclamation_statut CHECK (statut IN ('OUVERTE','ENVOYEE','REPONDUE','CLOTUREE')),
    CONSTRAINT ck_reclamation_type CHECK (type IN ('DETERIORATION','MAUVAISE_QUALITE','AUTRE')),
    CONSTRAINT ck_reclamation_qte CHECK (quantite_concernee > 0)
);

CREATE INDEX idx_reclamation_bc ON reclamation(id_bc);
CREATE INDEX idx_reclamation_bc_ligne ON reclamation(id_bc_ligne);
CREATE INDEX idx_reclamation_statut ON reclamation(statut);
CREATE INDEX idx_reclamation_numero ON reclamation(numero);

-- Fonction pour générer le numéro de BR (BR-YYYY-NNNN)
CREATE OR REPLACE FUNCTION generer_numero_br() RETURNS TRIGGER AS $$
DECLARE
    annee TEXT;
    seq INT;
    prefixe TEXT := 'BR-';
BEGIN
    annee := to_char(NEW.date_reception, 'YYYY');
    SELECT COALESCE(MAX(CAST(SUBSTRING(numero FROM 'BR-\d{4}-(\d+)') AS INT)), 0) + 1
    INTO seq
    FROM bon_reception
    WHERE numero LIKE prefixe || annee || '-%';
    NEW.numero := prefixe || annee || '-' || LPAD(seq::TEXT, 4, '0');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_br_numero
    BEFORE INSERT ON bon_reception
    FOR EACH ROW EXECUTE FUNCTION generer_numero_br();

-- Fonction pour générer le numéro de bon de retour (RET-YYYY-NNNN)
CREATE OR REPLACE FUNCTION generer_numero_retour() RETURNS TRIGGER AS $$
DECLARE
    annee TEXT;
    seq INT;
    prefixe TEXT := 'RET-';
BEGIN
    annee := to_char(NEW.date_retour, 'YYYY');
    SELECT COALESCE(MAX(CAST(SUBSTRING(numero FROM 'RET-\d{4}-(\d+)') AS INT)), 0) + 1
    INTO seq
    FROM bon_retour
    WHERE numero LIKE prefixe || annee || '-%';
    NEW.numero := prefixe || annee || '-' || LPAD(seq::TEXT, 4, '0');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_retour_numero
    BEFORE INSERT ON bon_retour
    FOR EACH ROW EXECUTE FUNCTION generer_numero_retour();

-- Fonction pour générer le numéro de réclamation (REC-YYYY-NNNN)
CREATE OR REPLACE FUNCTION generer_numero_reclamation() RETURNS TRIGGER AS $$
DECLARE
    annee TEXT;
    seq INT;
    prefixe TEXT := 'REC-';
BEGIN
    annee := to_char(NEW.date_reclamation, 'YYYY');
    SELECT COALESCE(MAX(CAST(SUBSTRING(numero FROM 'REC-\d{4}-(\d+)') AS INT)), 0) + 1
    INTO seq
    FROM reclamation
    WHERE numero LIKE prefixe || annee || '-%';
    NEW.numero := prefixe || annee || '-' || LPAD(seq::TEXT, 4, '0');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_reclamation_numero
    BEFORE INSERT ON reclamation
    FOR EACH ROW EXECUTE FUNCTION generer_numero_reclamation();

-- Vue pour le RAL (Reliquat) par ligne de BC : qte_commandee - qte_acceptee_cumulee
-- Note : la table bon_commande_ligne (M2) doit exister avec qte_commandee
CREATE OR REPLACE VIEW v_ral_par_ligne_bc AS
SELECT
    bcl.id AS id_bc_ligne,
    bcl.quantite AS qte_commandee,
    COALESCE(SUM(brl.qte_acceptee), 0) AS qte_acceptee_cumulee,
    (bcl.quantite - COALESCE(SUM(brl.qte_acceptee), 0)) AS reliquat
FROM bon_commande_ligne bcl
LEFT JOIN bon_reception_ligne brl ON brl.id_bc_ligne = bcl.id
LEFT JOIN bon_reception br ON br.id = brl.id_br AND br.statut = 'VALIDE'
GROUP BY bcl.id, bcl.quantite;

-- Vue pour le surplus cumulé par ligne de BC
CREATE OR REPLACE VIEW v_surplus_par_ligne_bc AS
SELECT
    bcl.id AS id_bc_ligne,
    COALESCE(SUM(brl.qte_surplus), 0) AS surplus_cumule
FROM bon_commande_ligne bcl
LEFT JOIN bon_reception_ligne brl ON brl.id_bc_ligne = bcl.id
LEFT JOIN bon_reception br ON br.id = brl.id_br AND br.statut = 'VALIDE'
GROUP BY bcl.id;

-- Vue pour les quantités retournées cumulées par ligne de BC
CREATE OR REPLACE VIEW v_retour_par_ligne_bc AS
SELECT
    bcl.id AS id_bc_ligne,
    COALESCE(SUM(brl.quantite), 0) AS quantite_retournee_cumulee
FROM bon_commande_ligne bcl
LEFT JOIN bon_retour_ligne brl ON brl.id_bc_ligne = bcl.id
LEFT JOIN bon_retour br ON br.id = brl.id_bon_retour AND br.statut = 'VALIDE'
GROUP BY bcl.id;