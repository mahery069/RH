-- Module 4B : Documents administratifs

-- Types de documents administratifs
CREATE TABLE type_document_admin (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(50)  NOT NULL UNIQUE,
    libelle             VARCHAR(100) NOT NULL,
    obligatoire         BOOLEAN      NOT NULL,
    duree_validite_mois INTEGER,
    confidentiel        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now()
);

-- Documents des employés
CREATE TABLE document_employe (
    id                  BIGSERIAL PRIMARY KEY,
    id_employe          BIGINT       NOT NULL REFERENCES employe(id),
    id_type_document    BIGINT       NOT NULL REFERENCES type_document_admin(id),
    id_document         BIGINT       REFERENCES document(id),
    date_emission       DATE,
    date_expiration     DATE,
    statut              VARCHAR(20)  NOT NULL,
    id_verificateur     BIGINT       REFERENCES utilisateur(id),
    commentaire         TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_document_employe_statut CHECK (statut IN ('EN_ATTENTE_VERIF','VALIDE','REFUSE','EXPIRE','ARCHIVE'))
);

CREATE INDEX idx_document_employe_employe ON document_employe(id_employe);
CREATE INDEX idx_document_employe_type ON document_employe(id_type_document);
CREATE INDEX idx_document_employe_statut ON document_employe(statut);

-- Ajout de champs manquants dans modele_tache
ALTER TABLE modele_tache ADD COLUMN ordre INTEGER NOT NULL DEFAULT 1;
ALTER TABLE modele_tache ADD COLUMN delai_jours INTEGER;

-- Ajout de champs manquants dans onboarding
ALTER TABLE onboarding ADD COLUMN id_modele BIGINT REFERENCES modele_onboarding(id);
ALTER TABLE onboarding ADD COLUMN date_fin_prevue DATE;

-- Ajout du champ numero_badge dans employe
ALTER TABLE employe ADD COLUMN numero_badge VARCHAR(20);

-- Ajout de champs manquants dans onboarding_tache
ALTER TABLE onboarding_tache ADD COLUMN id_responsable BIGINT REFERENCES utilisateur(id);
ALTER TABLE onboarding_tache ADD COLUMN commentaire TEXT;

-- Mise à jour des contraintes pour inclure FORMALITES_SOCIALES
ALTER TABLE modele_tache DROP CONSTRAINT IF EXISTS ck_modele_tache_categorie;
ALTER TABLE modele_tache ADD CONSTRAINT ck_modele_tache_categorie
    CHECK (categorie IN ('CONTRAT','BADGE','COMPTE','MATERIEL','FORMATION','PAIE','FORMALITES_SOCIALES'));

ALTER TABLE onboarding_tache DROP CONSTRAINT IF EXISTS ck_onboarding_tache_categorie;
ALTER TABLE onboarding_tache ADD CONSTRAINT ck_onboarding_tache_categorie
    CHECK (categorie IN ('CONTRAT','BADGE','COMPTE','MATERIEL','FORMATION','PAIE','FORMALITES_SOCIALES'));
