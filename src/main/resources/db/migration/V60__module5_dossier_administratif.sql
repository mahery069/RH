-- Module 5 : Dossier administratif du salarié

-- Informations complémentaires de l'employé
CREATE TABLE employe_info (
    id                  BIGSERIAL PRIMARY KEY,
    id_employe          BIGINT       NOT NULL UNIQUE REFERENCES employe(id),
    situation_familiale VARCHAR(50),
    nombre_enfants      INTEGER,
    nationalite         VARCHAR(100),
    numero_piece_identite VARCHAR(50),
    adresse             TEXT,
    ville               VARCHAR(100),
    telephone           VARCHAR(20),
    email_perso         VARCHAR(150),
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now()
);

-- Contacts d'urgence
CREATE TABLE contact_urgence (
    id              BIGSERIAL PRIMARY KEY,
    id_employe      BIGINT       NOT NULL REFERENCES employe(id) ON DELETE CASCADE,
    nom             VARCHAR(100) NOT NULL,
    lien_parente    VARCHAR(50)  NOT NULL,
    telephone       VARCHAR(20)  NOT NULL,
    ordre           INTEGER      NOT NULL DEFAULT 1,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_contact_urgence_employe ON contact_urgence(id_employe);

-- Habilitations d'accès au dossier par rôle et rubrique
CREATE TABLE habilitation_dossier (
    id          BIGSERIAL PRIMARY KEY,
    role        VARCHAR(50)  NOT NULL,
    rubrique    VARCHAR(50)  NOT NULL,
    niveau      VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_habilitation UNIQUE (role, rubrique),
    CONSTRAINT ck_habilitation_niveau CHECK (niveau IN ('AUCUN', 'LECTURE', 'ECRITURE')),
    CONSTRAINT ck_habilitation_rubrique CHECK (rubrique IN ('IDENTITE', 'COORDONNEES', 'CONTRAT_SALAIRE', 'DOCUMENTS', 'DOCUMENTS_CONFIDENTIELS', 'CONGES', 'TEMPS'))
);

CREATE INDEX idx_habilitation_role ON habilitation_dossier(role);

-- Log d'accès au dossier (audit)
CREATE TABLE acces_dossier_log (
    id          BIGSERIAL PRIMARY KEY,
    id_utilisateur BIGINT      NOT NULL REFERENCES utilisateur(id),
    id_employe  BIGINT       NOT NULL REFERENCES employe(id),
    rubrique    VARCHAR(50),
    action      VARCHAR(20)  NOT NULL,
    date_heure  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_acces_action CHECK (action IN ('LECTURE', 'MODIFICATION'))
);

CREATE INDEX idx_acces_dossier_utilisateur ON acces_dossier_log(id_utilisateur);
CREATE INDEX idx_acces_dossier_employe ON acces_dossier_log(id_employe);
CREATE INDEX idx_acces_dossier_date ON acces_dossier_log(date_heure);

-- Seeds d'habilitations par défaut
INSERT INTO habilitation_dossier (role, rubrique, niveau) VALUES
-- RH : ECRITURE partout
('RH', 'IDENTITE', 'ECRITURE'),
('RH', 'COORDONNEES', 'ECRITURE'),
('RH', 'CONTRAT_SALAIRE', 'ECRITURE'),
('RH', 'DOCUMENTS', 'ECRITURE'),
('RH', 'DOCUMENTS_CONFIDENTIELS', 'ECRITURE'),
('RH', 'CONGES', 'ECRITURE'),
('RH', 'TEMPS', 'ECRITURE'),
-- FINANCE : LECTURE sur CONTRAT_SALAIRE
('FINANCE', 'IDENTITE', 'AUCUN'),
('FINANCE', 'COORDONNEES', 'AUCUN'),
('FINANCE', 'CONTRAT_SALAIRE', 'LECTURE'),
('FINANCE', 'DOCUMENTS', 'AUCUN'),
('FINANCE', 'DOCUMENTS_CONFIDENTIELS', 'AUCUN'),
('FINANCE', 'CONGES', 'AUCUN'),
('FINANCE', 'TEMPS', 'AUCUN'),
-- DIRECTION : LECTURE sur IDENTITE, CONTRAT_SALAIRE, TEMPS, CONGES
('DIRECTION', 'IDENTITE', 'LECTURE'),
('DIRECTION', 'COORDONNEES', 'AUCUN'),
('DIRECTION', 'CONTRAT_SALAIRE', 'LECTURE'),
('DIRECTION', 'DOCUMENTS', 'AUCUN'),
('DIRECTION', 'DOCUMENTS_CONFIDENTIELS', 'AUCUN'),
('DIRECTION', 'CONGES', 'LECTURE'),
('DIRECTION', 'TEMPS', 'LECTURE'),
-- MANAGER : LECTURE sur IDENTITE (sans coordonnées personnelles), TEMPS, CONGES, pour son équipe seulement
-- (géré par code, pas par habilitations statiques)
('MANAGER', 'IDENTITE', 'LECTURE'),
('MANAGER', 'COORDONNEES', 'AUCUN'),
('MANAGER', 'CONTRAT_SALAIRE', 'AUCUN'),
('MANAGER', 'DOCUMENTS', 'AUCUN'),
('MANAGER', 'DOCUMENTS_CONFIDENTIELS', 'AUCUN'),
('MANAGER', 'CONGES', 'LECTURE'),
('MANAGER', 'TEMPS', 'LECTURE'),
-- EMPLOYE : LECTURE sur son dossier, ECRITURE sur ses COORDONNEES
-- (géré par code, pas par habilitations statiques)
('EMPLOYE', 'IDENTITE', 'LECTURE'),
('EMPLOYE', 'COORDONNEES', 'ECRITURE'),
('EMPLOYE', 'CONTRAT_SALAIRE', 'LECTURE'),
('EMPLOYE', 'DOCUMENTS', 'LECTURE'),
('EMPLOYE', 'DOCUMENTS_CONFIDENTIELS', 'AUCUN'),
('EMPLOYE', 'CONGES', 'LECTURE'),
('EMPLOYE', 'TEMPS', 'LECTURE'),
-- ADMIN : AUCUN accès aux données métier
('ADMIN', 'IDENTITE', 'AUCUN'),
('ADMIN', 'COORDONNEES', 'AUCUN'),
('ADMIN', 'CONTRAT_SALAIRE', 'AUCUN'),
('ADMIN', 'DOCUMENTS', 'AUCUN'),
('ADMIN', 'DOCUMENTS_CONFIDENTIELS', 'AUCUN'),
('ADMIN', 'CONGES', 'AUCUN'),
('ADMIN', 'TEMPS', 'AUCUN');
