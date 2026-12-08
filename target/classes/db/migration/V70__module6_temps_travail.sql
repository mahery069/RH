-- Module 6 : Temps de travail et pointage mobile

-- Régimes de travail
CREATE TABLE regime_travail (
    id                      BIGSERIAL PRIMARY KEY,
    code                    VARCHAR(50)  NOT NULL UNIQUE,
    libelle                 VARCHAR(100) NOT NULL,
    heures_par_jour         NUMERIC(4,2) NOT NULL,
    heures_par_semaine      NUMERIC(5,2) NOT NULL,
    tolerance_retard_minutes INTEGER,
    actif                   BOOLEAN      NOT NULL DEFAULT true,
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now()
);

-- Horaires par jour pour chaque régime
CREATE TABLE regime_jour (
    id              BIGSERIAL PRIMARY KEY,
    id_regime       BIGINT       NOT NULL REFERENCES regime_travail(id),
    jour_semaine    INTEGER      NOT NULL CHECK (jour_semaine BETWEEN 1 AND 7),
    heure_debut     TIME         NOT NULL,
    heure_fin       TIME         NOT NULL,
    pause_minutes   INTEGER,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_regime_jour UNIQUE (id_regime, jour_semaine)
);

CREATE INDEX idx_regime_jour_regime ON regime_jour(id_regime);

-- Affectation de régime à un employé
CREATE TABLE employe_regime (
    id              BIGSERIAL PRIMARY KEY,
    id_employe      BIGINT       NOT NULL REFERENCES employe(id),
    id_regime       BIGINT       NOT NULL REFERENCES regime_travail(id),
    date_debut      DATE         NOT NULL,
    date_fin        DATE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_employe_regime_employe ON employe_regime(id_employe);
CREATE INDEX idx_employe_regime_dates ON employe_regime(date_debut, date_fin);

-- Jours fériés
CREATE TABLE jour_ferie (
    id          BIGSERIAL PRIMARY KEY,
    date        DATE         NOT NULL UNIQUE,
    libelle     VARCHAR(100) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_jour_ferie_date ON jour_ferie(date);

-- Exceptions de planning (repos ou travail spécial)
CREATE TABLE planning_exception (
    id              BIGSERIAL PRIMARY KEY,
    id_employe      BIGINT       NOT NULL REFERENCES employe(id),
    date            DATE         NOT NULL,
    type            VARCHAR(20)  NOT NULL CHECK (type IN ('REPOS', 'TRAVAIL_SPECIAL')),
    heure_debut     TIME,
    heure_fin       TIME,
    motif           VARCHAR(200),
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_planning_exception UNIQUE (id_employe, date)
);

CREATE INDEX idx_planning_exception_employe ON planning_exception(id_employe);
CREATE INDEX idx_planning_exception_date ON planning_exception(date);

-- Sites de travail (pour pointage GPS)
CREATE TABLE site_travail (
    id              BIGSERIAL PRIMARY KEY,
    nom             VARCHAR(100) NOT NULL,
    latitude        NUMERIC(10,8) NOT NULL,
    longitude       NUMERIC(11,8) NOT NULL,
    rayon_metres    INTEGER      NOT NULL,
    actif           BOOLEAN      NOT NULL DEFAULT true,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now()
);

-- Affectation de site à un employé
CREATE TABLE employe_site (
    id              BIGSERIAL PRIMARY KEY,
    id_employe      BIGINT       NOT NULL REFERENCES employe(id),
    id_site         BIGINT       NOT NULL REFERENCES site_travail(id),
    date_debut      DATE         NOT NULL,
    date_fin        DATE,
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_employe_site_employe ON employe_site(id_employe);
CREATE INDEX idx_employe_site_dates ON employe_site(date_debut, date_fin);

-- Appareils autorisés pour un employé
CREATE TABLE appareil_employe (
    id                      BIGSERIAL PRIMARY KEY,
    id_employe              BIGINT       NOT NULL REFERENCES employe(id),
    identifiant_hash        VARCHAR(100) NOT NULL,
    nom_appareil            VARCHAR(100),
    plateforme              VARCHAR(20)  NOT NULL CHECK (plateforme IN ('ANDROID', 'IOS', 'NAVIGATEUR')),
    statut                  VARCHAR(20)  NOT NULL CHECK (statut IN ('ACTIF', 'EN_ATTENTE', 'REVOQUE')),
    date_enregistrement     TIMESTAMP    NOT NULL DEFAULT now(),
    created_at              TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_appareil_employe_employe ON appareil_employe(id_employe);
CREATE INDEX idx_appareil_employe_hash ON appareil_employe(identifiant_hash);

-- Jetons QR utilisés (pour éviter la réutilisation)
CREATE TABLE jeton_qr_utilise (
    nonce               VARCHAR(100) PRIMARY KEY,
    id_employe          BIGINT       NOT NULL REFERENCES employe(id),
    date_utilisation    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_jeton_qr_date ON jeton_qr_utilise(date_utilisation);

-- Pointages
CREATE TABLE pointage (
    id                  BIGSERIAL PRIMARY KEY,
    id_employe          BIGINT       NOT NULL REFERENCES employe(id),
    date_pointage       DATE         NOT NULL,
    heure_entree        TIME         NOT NULL,
    heure_sortie        TIME,
    source              VARCHAR(20)  NOT NULL CHECK (source IN ('MANUEL', 'IMPORT', 'BORNE')),
    mode                VARCHAR(20)  NOT NULL CHECK (mode IN ('QR', 'GPS', 'MANUEL')),
    id_site             BIGINT       REFERENCES site_travail(id),
    distance_m          NUMERIC(10,2),
    precision_m         NUMERIC(10,2),
    id_appareil         BIGINT       REFERENCES appareil_employe(id),
    a_verifier          BOOLEAN      NOT NULL DEFAULT false,
    statut              VARCHAR(20)  NOT NULL CHECK (statut IN ('SAISI', 'VALIDE', 'ANOMALIE', 'CORRIGE')),
    id_saisi_par        BIGINT       REFERENCES utilisateur(id),
    commentaire         TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_pointage_employe ON pointage(id_employe);
CREATE INDEX idx_pointage_date ON pointage(date_pointage);
CREATE INDEX idx_pointage_statut ON pointage(statut);

-- Anomalies de pointage
CREATE TABLE anomalie_pointage (
    id                  BIGSERIAL PRIMARY KEY,
    id_employe          BIGINT       NOT NULL REFERENCES employe(id),
    id_pointage         BIGINT       REFERENCES pointage(id),
    date                DATE         NOT NULL,
    type                VARCHAR(50)  NOT NULL CHECK (type IN ('ENTREE_SANS_SORTIE', 'SORTIE_SANS_ENTREE', 'CHEVAUCHEMENT', 'DUREE_EXCESSIVE', 'POINTAGE_JOUR_REPOS', 'ABSENCE_NON_JUSTIFIEE', 'HORS_ZONE', 'APPAREIL_INCONNU', 'SCAN_TROP_RAPIDE')),
    statut              VARCHAR(20)  NOT NULL CHECK (statut IN ('OUVERTE', 'CORRIGEE', 'IGNOREE')),
    date_detection      TIMESTAMP    NOT NULL DEFAULT now(),
    id_traitant         BIGINT       REFERENCES utilisateur(id),
    commentaire         TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_anomalie_employe ON anomalie_pointage(id_employe);
CREATE INDEX idx_anomalie_date ON anomalie_pointage(date);
CREATE INDEX idx_anomalie_statut ON anomalie_pointage(statut);

-- Clôture mensuelle des temps
CREATE TABLE cloture_temps (
    id              BIGSERIAL PRIMARY KEY,
    annee           INTEGER      NOT NULL,
    mois            INTEGER      NOT NULL CHECK (mois BETWEEN 1 AND 12),
    statut          VARCHAR(20)  NOT NULL CHECK (statut IN ('OUVERT', 'CLOTURE')),
    date_cloture    TIMESTAMP,
    id_cloture_par  BIGINT       REFERENCES utilisateur(id),
    created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_cloture_periode UNIQUE (annee, mois)
);

CREATE INDEX idx_cloture_periode ON cloture_temps(annee, mois);

-- Seeds : régime standard 40h du lundi au vendredi
INSERT INTO regime_travail (code, libelle, heures_par_jour, heures_par_semaine, tolerance_retard_minutes) VALUES
('STD_40H', 'Standard 40h', 8.00, 40.00, 15);

INSERT INTO regime_jour (id_regime, jour_semaine, heure_debut, heure_fin, pause_minutes) VALUES
((SELECT id FROM regime_travail WHERE code = 'STD_40H'), 1, '08:00:00', '17:00:00', 60),  -- Lundi
((SELECT id FROM regime_travail WHERE code = 'STD_40H'), 2, '08:00:00', '17:00:00', 60),  -- Mardi
((SELECT id FROM regime_travail WHERE code = 'STD_40H'), 3, '08:00:00', '17:00:00', 60),  -- Mercredi
((SELECT id FROM regime_travail WHERE code = 'STD_40H'), 4, '08:00:00', '17:00:00', 60),  -- Jeudi
((SELECT id FROM regime_travail WHERE code = 'STD_40H'), 5, '08:00:00', '17:00:00', 60);  -- Vendredi

-- Site de test
INSERT INTO site_travail (nom, latitude, longitude, rayon_metres) VALUES
('Siège', -18.8792, 47.5079, 100);
