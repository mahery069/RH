CREATE TABLE role (
    id       BIGSERIAL PRIMARY KEY,
    code     VARCHAR(30)  NOT NULL UNIQUE,
    libelle  VARCHAR(100) NOT NULL
);

INSERT INTO role(code, libelle) VALUES
 ('ADMIN', 'Administrateur'),
 ('MANAGER', 'Manager'),
 ('RH', 'Ressources humaines'),
 ('FINANCE', 'Finance'),
 ('DIRECTION', 'Direction'),
 ('EVALUATEUR', 'Evaluateur'),
 ('CANDIDAT', 'Candidat'),
 ('EMPLOYE', 'Employe');

CREATE TABLE utilisateur (
    id                 BIGSERIAL PRIMARY KEY,
    login              VARCHAR(60)  NOT NULL UNIQUE,
    mot_de_passe_hash  VARCHAR(100) NOT NULL,
    id_role            BIGINT       NOT NULL REFERENCES role(id),
    actif              BOOLEAN      NOT NULL DEFAULT TRUE,
    id_employe         BIGINT,
    id_candidat        BIGINT,
    created_at         TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE parametre_systeme (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(60)  NOT NULL UNIQUE,
    valeur       VARCHAR(200) NOT NULL,
    type_valeur  VARCHAR(20)  NOT NULL,
    description  VARCHAR(255),
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_parametre_type CHECK (type_valeur IN ('INTEGER','DECIMAL','TEXT'))
);

INSERT INTO parametre_systeme(code, valeur, type_valeur, description) VALUES
 ('DUREE_MAX_CE_MOIS', '6', 'INTEGER', 'Duree maximale d un CE en mois'),
 ('DUREE_MAX_CDD_MOIS', '24', 'INTEGER', 'Duree maximale d un CDD en mois'),
 ('MAX_RENOUVELLEMENT_CE', '1', 'INTEGER', 'Nombre maximal de renouvellements d un CE'),
 ('MAX_RENOUVELLEMENT_CDD', '1', 'INTEGER', 'Nombre maximal de renouvellements d un CDD'),
 ('PLAFOND_BUDGET_VALIDATION_AUTO', '5000000', 'DECIMAL', 'Plafond du budget pour la validation Finance automatique'),
 ('DELAI_REPONSE_PROPOSITION_JOURS', '7', 'INTEGER', 'Delai de reponse a une proposition d embauche'),
 ('DELAI_ALERTE_FIN_CONTRAT_JOURS', '30', 'INTEGER', 'Alerte avant la fin d un contrat'),
 ('DELAI_RELANCE_VALIDATION_JOURS', '3', 'INTEGER', 'Delai avant relance d une validation en attente');

CREATE TABLE journal_mouvement (
    id              BIGSERIAL PRIMARY KEY,
    entite          VARCHAR(50) NOT NULL,
    id_entite       BIGINT,
    action          VARCHAR(60) NOT NULL,
    ancien_etat     VARCHAR(60),
    nouvel_etat     VARCHAR(60),
    id_utilisateur  BIGINT REFERENCES utilisateur(id),
    date_heure      TIMESTAMP NOT NULL DEFAULT now(),
    commentaire     TEXT
);

CREATE INDEX idx_journal_entite ON journal_mouvement(entite, id_entite);
CREATE INDEX idx_journal_date   ON journal_mouvement(date_heure);

CREATE FUNCTION interdire_modification_journal() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Le journal des mouvements ne peut pas etre modifie ni supprime';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_journal_immuable
    BEFORE UPDATE OR DELETE ON journal_mouvement
    FOR EACH ROW EXECUTE FUNCTION interdire_modification_journal();

CREATE TABLE notification (
    id               BIGSERIAL PRIMARY KEY,
    id_destinataire  BIGINT       NOT NULL REFERENCES utilisateur(id),
    message          VARCHAR(500) NOT NULL,
    lien             VARCHAR(255),
    lue              BOOLEAN      NOT NULL DEFAULT FALSE,
    date_creation    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_dest ON notification(id_destinataire, lue);

CREATE TABLE document (
    id                BIGSERIAL PRIMARY KEY,
    nom_fichier       VARCHAR(255) NOT NULL,
    nom_stockage      VARCHAR(100) NOT NULL UNIQUE,
    type_document     VARCHAR(30)  NOT NULL,
    taille            BIGINT       NOT NULL,
    entite_type       VARCHAR(50),
    entite_id         BIGINT,
    id_televerse_par  BIGINT REFERENCES utilisateur(id),
    date_depot        TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_document_type CHECK (type_document IN ('CV','CONTRAT','PIECE_IDENTITE','AUTRE'))
);

CREATE INDEX idx_document_entite ON document(entite_type, entite_id);