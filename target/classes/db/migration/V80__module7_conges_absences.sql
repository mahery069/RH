-- Module 7 : Congés et absences

-- Types de congés
CREATE TABLE type_conge (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(50)  NOT NULL UNIQUE,
    libelle             VARCHAR(100) NOT NULL,
    deduit_solde        BOOLEAN      NOT NULL,
    auto_approbation    BOOLEAN      NOT NULL DEFAULT false,
    preavis_jours       INTEGER,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now()
);

-- Droits de congés par type de contrat
CREATE TABLE droit_conge (
    id                      BIGSERIAL PRIMARY KEY,
    id_type_contrat         BIGINT       NOT NULL REFERENCES type_contrat(id),
    id_type_conge           BIGINT       NOT NULL REFERENCES type_conge(id),
    jours_par_periode       NUMERIC(5,2) NOT NULL,
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_droit_conge UNIQUE (id_type_contrat, id_type_conge)
);

CREATE INDEX idx_droit_conge_type_contrat ON droit_conge(id_type_contrat);

-- Grille d'ancienneté pour congés supplémentaires
CREATE TABLE grille_anciennete_conge (
    id                      BIGSERIAL PRIMARY KEY,
    id_type_conge           BIGINT       NOT NULL REFERENCES type_conge(id),
    anciennete_annees       INTEGER      NOT NULL,
    jours_supplementaires   NUMERIC(5,2) NOT NULL,
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_grille_anciennete_type_conge ON grille_anciennete_conge(id_type_conge);

-- Solde de congés d'un employé
CREATE TABLE solde_conge (
    id                      BIGSERIAL PRIMARY KEY,
    id_employe              BIGINT       NOT NULL REFERENCES employe(id),
    id_type_conge           BIGINT       NOT NULL REFERENCES type_conge(id),
    annee                   INTEGER      NOT NULL,
    solde_initial           NUMERIC(5,2) NOT NULL DEFAULT 0,
    solde_actuel            NUMERIC(5,2) NOT NULL DEFAULT 0,
    report_max_jours        INTEGER      DEFAULT 0,
    report_expire_le        DATE,
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_solde_conge UNIQUE (id_employe, id_type_conge, annee)
);

CREATE INDEX idx_solde_conge_employe ON solde_conge(id_employe);
CREATE INDEX idx_solde_conge_annee ON solde_conge(annee);

-- Mouvements de solde (acquisition, prise, report, expiration)
CREATE TABLE mouvement_solde (
    id                      BIGSERIAL PRIMARY KEY,
    id_solde                BIGINT       NOT NULL REFERENCES solde_conge(id),
    type_mouvement          VARCHAR(20)  NOT NULL CHECK (type_mouvement IN ('ACQUISITION', 'PRISE', 'REPORT', 'EXPIRATION', 'ANNULATION')),
    nombre_jours            NUMERIC(5,2) NOT NULL,
    solde_avant             NUMERIC(5,2) NOT NULL,
    solde_apres             NUMERIC(5,2) NOT NULL,
    date_mouvement          DATE         NOT NULL,
    id_demande_conge        BIGINT,
    commentaire             TEXT,
    created_at              TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_mouvement_solde_solde ON mouvement_solde(id_solde);
CREATE INDEX idx_mouvement_solde_date ON mouvement_solde(date_mouvement);

-- Demandes de congé
CREATE TABLE demande_conge (
    id                      BIGSERIAL PRIMARY KEY,
    id_employe              BIGINT       NOT NULL REFERENCES employe(id),
    id_type_conge           BIGINT       NOT NULL REFERENCES type_conge(id),
    date_debut              DATE         NOT NULL,
    demi_debut              BOOLEAN      NOT NULL DEFAULT false,
    date_fin                DATE         NOT NULL,
    demi_fin                BOOLEAN      NOT NULL DEFAULT false,
    nb_jours                NUMERIC(5,2) NOT NULL,
    motif                   TEXT,
    motifs_auto             TEXT,
    statut                  VARCHAR(20)  NOT NULL CHECK (statut IN ('BROUILLON', 'SOUMISE', 'VALIDEE_MANAGER', 'APPROUVEE', 'REFUSEE', 'ANNULEE', 'REVOQUEE')),
    id_justificatif_document BIGINT      REFERENCES document(id),
    date_creation           DATE         NOT NULL DEFAULT CURRENT_DATE,
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_demande_conge_employe ON demande_conge(id_employe);
CREATE INDEX idx_demande_conge_statut ON demande_conge(statut);
CREATE INDEX idx_demande_conge_dates ON demande_conge(date_debut, date_fin);

ALTER TABLE mouvement_solde
    ADD CONSTRAINT fk_mouvement_solde_demande
    FOREIGN KEY (id_demande_conge) REFERENCES demande_conge(id);

-- Validations de demande de congé
CREATE TABLE validation_conge (
    id                      BIGSERIAL PRIMARY KEY,
    id_demande              BIGINT       NOT NULL REFERENCES demande_conge(id),
    etape                   VARCHAR(20)  NOT NULL CHECK (etape IN ('MANAGER', 'RH')),
    id_validateur           BIGINT       NOT NULL REFERENCES utilisateur(id),
    decision                VARCHAR(20)  NOT NULL CHECK (decision IN ('EN_ATTENTE', 'APPROUVEE', 'REFUSEE')),
    automatique             BOOLEAN      NOT NULL DEFAULT false,
    commentaire             TEXT,
    date_decision           TIMESTAMP    NOT NULL DEFAULT now(),
    created_at              TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_validation_conge_demande ON validation_conge(id_demande);

-- Absences (congés approuvés, maladie, etc.)
CREATE TABLE absence (
    id                      BIGSERIAL PRIMARY KEY,
    id_employe              BIGINT       NOT NULL REFERENCES employe(id),
    nature                  VARCHAR(50)  NOT NULL CHECK (nature IN ('CONGE', 'MALADIE', 'ABSENCE_INJUSTIFIEE', 'AUTORISATION', 'AUTRE')),
    id_type_conge           BIGINT       REFERENCES type_conge(id),
    id_demande_conge        BIGINT       REFERENCES demande_conge(id),
    date_debut              DATE         NOT NULL,
    date_fin                DATE         NOT NULL,
    nb_jours                NUMERIC(5,2) NOT NULL,
    statut_justificatif     VARCHAR(20)  NOT NULL CHECK (statut_justificatif IN ('NON_REQUIS', 'A_FOURNIR', 'FOURNI', 'VALIDE', 'REFUSE')),
    id_document             BIGINT       REFERENCES document(id),
    declare_par             BIGINT       REFERENCES utilisateur(id),
    date_declaration        DATE         NOT NULL DEFAULT CURRENT_DATE,
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_absence_employe ON absence(id_employe);
CREATE INDEX idx_absence_dates ON absence(date_debut, date_fin);
CREATE INDEX idx_absence_nature ON absence(nature);

-- Périodes de blocage de congés
CREATE TABLE periode_blocage_conge (
    id              BIGSERIAL PRIMARY KEY,
    date_debut      DATE         NOT NULL,
    date_fin        DATE         NOT NULL,
    motif           VARCHAR(200) NOT NULL,
    actif           BOOLEAN      NOT NULL DEFAULT true,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_periode_blocage_dates ON periode_blocage_conge(date_debut, date_fin);

-- Seeds : types de congés d'exemple
INSERT INTO type_conge (code, libelle, deduit_solde, auto_approbation, preavis_jours) VALUES
('CP', 'Congé payé', true, true, 2),
('MALADIE', 'Arrêt maladie', false, false, 0),
('MATERNITE', 'Congé maternité', false, false, 30),
('SS', 'Sans solde', false, false, 7),
('AUTH', 'Autorisation absence', false, true, 1);
