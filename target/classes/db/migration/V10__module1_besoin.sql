-- MODULE 1 : Expression du besoin en personnel
-- Convention Flyway : M0 = V1..V9, M1 = V10..V19, M2 = V20..V29, M3 = V30.., M4 = V40..
-- Les cles etrangeres vers utilisateur (M0) et affectation (M4) seront ajoutees par ces modules.

CREATE SEQUENCE seq_poste_code START 1;
CREATE SEQUENCE seq_demande_reference START 1;

CREATE TABLE motif_demande (
    id       BIGSERIAL PRIMARY KEY,
    code     VARCHAR(50)  NOT NULL UNIQUE,
    libelle  VARCHAR(150) NOT NULL
);

CREATE TABLE departement (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(30)  NOT NULL UNIQUE,
    nom             VARCHAR(150) NOT NULL,
    id_parent       BIGINT REFERENCES departement(id),
    id_responsable  BIGINT,
    actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_departement_parent CHECK (id_parent IS NULL OR id_parent <> id)
);

CREATE TABLE poste (
    id                 BIGSERIAL PRIMARY KEY,
    code               VARCHAR(20)  NOT NULL UNIQUE,
    intitule           VARCHAR(150) NOT NULL,
    id_departement     BIGINT       NOT NULL REFERENCES departement(id),
    description        TEXT,
    salaire_min        NUMERIC(14,2),
    salaire_max        NUMERIC(14,2),
    effectif_autorise  INTEGER      NOT NULL,
    statut             VARCHAR(20)  NOT NULL,
    created_at         TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_poste_statut   CHECK (statut IN ('PROPOSE','ACTIF','GELE','SUPPRIME')),
    CONSTRAINT ck_poste_effectif CHECK (effectif_autorise > 0),
    CONSTRAINT ck_poste_salaires CHECK (salaire_min IS NULL OR salaire_max IS NULL OR salaire_min <= salaire_max)
);

CREATE TABLE demande_recrutement (
    id                       BIGSERIAL PRIMARY KEY,
    reference                VARCHAR(30)   NOT NULL UNIQUE,
    type                     VARCHAR(20)   NOT NULL,
    id_poste                 BIGINT        NOT NULL REFERENCES poste(id),
    id_departement           BIGINT        NOT NULL REFERENCES departement(id),
    effectif_demande         INTEGER       NOT NULL,
    id_motif                 BIGINT        NOT NULL REFERENCES motif_demande(id),
    commentaire_motif        TEXT,
    budget_propose           NUMERIC(14,2) NOT NULL,
    date_souhaitee           DATE          NOT NULL,
    id_affectation_remplacee BIGINT,
    id_demandeur             BIGINT        NOT NULL,
    statut                   VARCHAR(30)   NOT NULL,
    date_creation            TIMESTAMP     NOT NULL DEFAULT now(),
    created_at               TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at               TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_demande_type    CHECK (type IN ('CREATION','REMPLACEMENT')),
    CONSTRAINT ck_demande_statut  CHECK (statut IN ('BROUILLON','SOUMISE','VALIDEE_RH','VALIDEE_FINANCE','VALIDEE_DIRECTION','LANCEE','REJETEE','ANNULEE')),
    CONSTRAINT ck_demande_effectif CHECK (effectif_demande >= 1),
    CONSTRAINT ck_demande_budget  CHECK (budget_propose > 0),
    CONSTRAINT ck_demande_remplacement CHECK (type <> 'REMPLACEMENT' OR (id_affectation_remplacee IS NOT NULL AND effectif_demande = 1))
);

CREATE TABLE validation (
    id              BIGSERIAL PRIMARY KEY,
    id_demande      BIGINT      NOT NULL REFERENCES demande_recrutement(id),
    ordre_etape     INTEGER     NOT NULL,
    role_requis     VARCHAR(20) NOT NULL,
    id_validateur   BIGINT,
    decision        VARCHAR(20) NOT NULL,
    automatique     BOOLEAN     NOT NULL DEFAULT FALSE,
    commentaire     TEXT,
    date_decision   TIMESTAMP,
    date_creation   TIMESTAMP   NOT NULL DEFAULT now(),
    CONSTRAINT ck_validation_role     CHECK (role_requis IN ('RH','FINANCE','DIRECTION')),
    CONSTRAINT ck_validation_decision CHECK (decision IN ('EN_ATTENTE','APPROUVEE','REJETEE','RENVOYEE'))
);

CREATE INDEX idx_poste_departement   ON poste(id_departement);
CREATE INDEX idx_poste_statut        ON poste(statut);
CREATE INDEX idx_demande_statut      ON demande_recrutement(statut);
CREATE INDEX idx_demande_poste       ON demande_recrutement(id_poste);
CREATE INDEX idx_demande_demandeur   ON demande_recrutement(id_demandeur);
CREATE INDEX idx_validation_demande  ON validation(id_demande);
CREATE INDEX idx_validation_attente  ON validation(decision, role_requis);
