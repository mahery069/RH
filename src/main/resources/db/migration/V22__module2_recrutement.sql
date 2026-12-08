-- MODULE 2 : Recrutement / offre et candidature (version 22)

-- CREATE TABLE candidat (
--     id              BIGSERIAL PRIMARY KEY,
--     nom             VARCHAR(100) NOT NULL,
--     prenom          VARCHAR(100) NOT NULL,
--     email           VARCHAR(150) NOT NULL UNIQUE,
--     telephone       VARCHAR(30),
--     date_naissance  DATE,
--     adresse         TEXT,
--     created_at      TIMESTAMP NOT NULL DEFAULT now(),
--     updated_at      TIMESTAMP NOT NULL DEFAULT now(),
--     CONSTRAINT ck_candidat_email CHECK (email <> '')
-- );

CREATE TABLE offre_recrutement (
    id                 BIGSERIAL PRIMARY KEY,
    id_demande         BIGINT NOT NULL UNIQUE REFERENCES demande_recrutement(id),
    reference          VARCHAR(30) NOT NULL UNIQUE,
    intitule           VARCHAR(150) NOT NULL,
    description        TEXT,
    lieu               VARCHAR(200),
    date_publication   DATE,
    date_cloture       DATE,
    statut             VARCHAR(25) NOT NULL,
    motif_cloture      TEXT,
    created_at         TIMESTAMP NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT ck_offre_statut CHECK (statut IN ('BROUILLON','PUBLIEE','CLOTUREE','ANNULEE'))
);

CREATE TABLE candidature (
    id                 BIGSERIAL PRIMARY KEY,
    id_offre           BIGINT NOT NULL REFERENCES offre_recrutement(id),
    id_candidat        BIGINT NOT NULL REFERENCES candidat(id),
    date_candidature   TIMESTAMP NOT NULL DEFAULT now(),
    statut             VARCHAR(30) NOT NULL,
    motif              TEXT,
    cv_nom             VARCHAR(255),
    created_at         TIMESTAMP NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT ck_candidature_statut CHECK (statut IN ('EN_ATTENTE','RETENUE','LISTE_ATTENTE','PROPOSITION_ENVOYEE','ACCEPTEE','REFUSEE','CLOTUREE')),
    CONSTRAINT uq_candidature_offre_candidat UNIQUE (id_offre, id_candidat)
);

CREATE TABLE entretien (
    id                BIGSERIAL PRIMARY KEY,
    id_candidature    BIGINT NOT NULL REFERENCES candidature(id),
    date_entretien    DATE NOT NULL,
    lieu              VARCHAR(200),
    statut            VARCHAR(25) NOT NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT ck_entretien_statut CHECK (statut IN ('PLANIFIE','REALISE','ANNULE'))
);

CREATE TABLE evaluateur (
    id           BIGSERIAL PRIMARY KEY,
    nom          VARCHAR(100) NOT NULL,
    prenom       VARCHAR(100) NOT NULL,
    email        VARCHAR(150) NOT NULL UNIQUE,
    role         VARCHAR(50),
    created_at   TIMESTAMP NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE evaluation (
    id               BIGSERIAL PRIMARY KEY,
    id_entretien     BIGINT NOT NULL REFERENCES entretien(id),
    id_evaluateur    BIGINT NOT NULL REFERENCES evaluateur(id),
    note             NUMERIC(4,2) NOT NULL,
    commentaire      TEXT,
    created_at       TIMESTAMP NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT ck_evaluation_note CHECK (note >= 0 AND note <= 20),
    CONSTRAINT uq_evaluation_evaluateur UNIQUE (id_entretien, id_evaluateur)
);

CREATE INDEX idx_candidature_offre ON candidature(id_offre);
CREATE INDEX idx_candidature_statut ON candidature(statut);
CREATE INDEX idx_entretien_candidature ON entretien(id_candidature);
CREATE INDEX idx_offre_demande ON offre_recrutement(id_demande);
