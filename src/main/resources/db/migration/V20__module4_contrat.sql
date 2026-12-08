-- Module 4 : Contrat et Onboarding

-- Types de contrats
CREATE TABLE type_contrat (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    libelle     VARCHAR(100) NOT NULL,
    a_date_fin  BOOLEAN      NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now()
);

INSERT INTO type_contrat(code, libelle, a_date_fin) VALUES
('CE', 'CDD d''essai', TRUE),
('CDD', 'Contrat à durée déterminée', TRUE),
('CDI', 'Contrat à durée indéterminée', FALSE);

-- Séquence pour les numéros de contrat
CREATE SEQUENCE seq_contrat_numero START 1;

-- Employés
CREATE TABLE employe (
    id              BIGSERIAL PRIMARY KEY,
    matricule       VARCHAR(20)  NOT NULL UNIQUE,
    nom             VARCHAR(100) NOT NULL,
    prenom          VARCHAR(100) NOT NULL,
    date_naissance  DATE,
    email           VARCHAR(150),
    telephone       VARCHAR(20),
    adresse         TEXT,
    date_embauche   DATE,
    statut          VARCHAR(20)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_employe_statut CHECK (statut IN ('ACTIF','INACTIF','SORTI'))
);

-- Contrats
CREATE TABLE contrat (
    id                  BIGSERIAL PRIMARY KEY,
    numero              VARCHAR(50)  NOT NULL UNIQUE,
    id_employe          BIGINT       NOT NULL REFERENCES employe(id),
    id_type_contrat     BIGINT       NOT NULL REFERENCES type_contrat(id),
    id_contrat_precedent BIGINT      REFERENCES contrat(id),
    date_debut          DATE         NOT NULL,
    date_fin            DATE,
    salaire_base        NUMERIC(14,2),
    statut              VARCHAR(20)  NOT NULL,
    date_signature      DATE,
    motif_fin           VARCHAR(255),
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_contrat_statut CHECK (statut IN ('CREE','VALIDE','SIGNE','TERMINE','ROMPU'))
);

CREATE INDEX idx_contrat_employe ON contrat(id_employe);
CREATE INDEX idx_contrat_type ON contrat(id_type_contrat);
CREATE INDEX idx_contrat_statut ON contrat(statut);

-- Affectations
CREATE TABLE affectation (
    id          BIGSERIAL PRIMARY KEY,
    id_employe  BIGINT       NOT NULL REFERENCES employe(id),
    id_poste    BIGINT       NOT NULL,
    id_contrat  BIGINT       NOT NULL REFERENCES contrat(id),
    date_debut  DATE         NOT NULL,
    date_fin    DATE,
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_affectation_employe ON affectation(id_employe);
CREATE INDEX idx_affectation_poste ON affectation(id_poste);
CREATE INDEX idx_affectation_contrat ON affectation(id_contrat);

-- Modèles d'onboarding
CREATE TABLE modele_onboarding (
    id          BIGSERIAL PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL,
    description TEXT,
    actif       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now()
);

-- Modèles de tâches d'onboarding
CREATE TABLE modele_tache (
    id                    BIGSERIAL PRIMARY KEY,
    id_modele_onboarding  BIGINT       NOT NULL REFERENCES modele_onboarding(id),
    categorie             VARCHAR(20)  NOT NULL,
    libelle               VARCHAR(200) NOT NULL,
    obligatoire           BOOLEAN      NOT NULL,
    responsable           VARCHAR(100),
    created_at            TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at            TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_modele_tache_categorie CHECK (categorie IN ('CONTRAT','BADGE','COMPTE','MATERIEL','FORMATION','PAIE'))
);

CREATE INDEX idx_modele_tache_modele ON modele_tache(id_modele_onboarding);

-- Onboardings
CREATE TABLE onboarding (
    id          BIGSERIAL PRIMARY KEY,
    id_employe  BIGINT       NOT NULL REFERENCES employe(id),
    id_contrat  BIGINT       NOT NULL REFERENCES contrat(id),
    statut      VARCHAR(20)  NOT NULL,
    date_debut  DATE,
    date_fin    DATE,
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_onboarding_statut CHECK (statut IN ('EN_COURS','TERMINE','ANNULE'))
);

CREATE INDEX idx_onboarding_employe ON onboarding(id_employe);
CREATE INDEX idx_onboarding_contrat ON onboarding(id_contrat);
CREATE INDEX idx_onboarding_statut ON onboarding(statut);

-- Tâches d'onboarding
CREATE TABLE onboarding_tache (
    id            BIGSERIAL PRIMARY KEY,
    id_onboarding BIGINT       NOT NULL REFERENCES onboarding(id),
    categorie     VARCHAR(20)  NOT NULL,
    libelle       VARCHAR(200) NOT NULL,
    responsable   VARCHAR(100),
    echeance      DATE,
    statut        VARCHAR(20)  NOT NULL,
    date_realisation DATE,
    obligatoire   BOOLEAN      NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_onboarding_tache_categorie CHECK (categorie IN ('CONTRAT','BADGE','COMPTE','MATERIEL','FORMATION','PAIE')),
    CONSTRAINT ck_onboarding_tache_statut CHECK (statut IN ('A_FAIRE','EN_COURS','FAIT','BLOQUEE'))
);

CREATE INDEX idx_onboarding_tache_onboarding ON onboarding_tache(id_onboarding);
CREATE INDEX idx_onboarding_tache_statut ON onboarding_tache(statut);

-- Clés étrangères pour affectation (poste sera ajouté après création de la table poste)
-- La table poste existe déjà dans le module 1, donc on ajoute la FK
ALTER TABLE affectation 
ADD CONSTRAINT fk_affectation_poste 
FOREIGN KEY (id_poste) REFERENCES poste(id);
