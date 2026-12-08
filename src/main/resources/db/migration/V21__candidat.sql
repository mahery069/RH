-- Candidats pour l'intégration recrutement -> contrat
CREATE TABLE IF NOT EXISTS candidat (
    -- Identifiant
    id                      BIGSERIAL PRIMARY KEY,
    reference               VARCHAR(30) UNIQUE,

    -- Informations personnelles
    nom                     VARCHAR(100) NOT NULL,
    prenom                  VARCHAR(100) NOT NULL,
    email                   VARCHAR(150) UNIQUE,
    telephone               VARCHAR(30),
    date_naissance          DATE,
    adresse                 TEXT,

    -- Candidature et recrutement
    cv                      TEXT,
    lettre_motivation       TEXT,
    id_poste                BIGINT,
    statut                  VARCHAR(40) NOT NULL DEFAULT 'NOUVEAU',
    questionnaire_reponse   TEXT,
    date_questionnaire      DATE,
    date_validation_rh      DATE,

    -- Traçabilité
    date_creation           TIMESTAMP NOT NULL DEFAULT NOW(),
    created_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP NOT NULL DEFAULT NOW(),

    -- Liens avec les autres entités
    id_employe_cree          BIGINT,
    id_contrat_cree          BIGINT,

    -- Contraintes
    CONSTRAINT ck_candidat_email
        CHECK (email IS NULL OR email <> ''),

    CONSTRAINT ck_candidat_statut
        CHECK (
            statut IN (
                'NOUVEAU',
                'QUESTIONNAIRE_ENVOYE',
                'QUESTIONNAIRE_REPONDU',
                'EN_ATTENTE_VALIDATION_RH',
                'ACCEPTE',
                'REFUSE'
            )
        )
);

CREATE INDEX idx_candidat_statut ON candidat(statut);
CREATE INDEX idx_candidat_poste ON candidat(id_poste);

ALTER TABLE candidat
ADD CONSTRAINT fk_candidat_poste
FOREIGN KEY (id_poste) REFERENCES poste(id);
