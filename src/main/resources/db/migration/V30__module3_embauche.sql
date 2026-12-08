-- MODULE 3 : Selection et embauche
-- Convention Flyway : M0 = V1..V9, M1 = V10..V19, M2 = V20..V29, M3 = V30..V39, M4 = V40..
-- Les cles etrangeres vers candidature / candidat (M2) seront ajoutees par le module 2.
-- Les tables contrat, affectation et onboarding (M4) referenceront employe(id).

-- T5 - Compteur de matricule par annee : EMP-AAAA-NNNN, numerotation qui repart a 1 chaque annee.
-- Incremente par un UPDATE atomique (verrou de ligne) dans la transaction de conversion :
-- deux embauches simultanees ne peuvent pas obtenir le meme numero (M3-RG07).
CREATE TABLE compteur_matricule (
    annee           INTEGER PRIMARY KEY,
    dernier_numero  INTEGER NOT NULL DEFAULT 0
);

ALTER TABLE employe ADD COLUMN IF NOT EXISTS id_candidat BIGINT UNIQUE;

-- Catalogue des conditions gere par la RH (ecran E04)
CREATE TABLE condition_embauche (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(40)  NOT NULL UNIQUE,
    libelle      VARCHAR(255) NOT NULL,
    obligatoire  BOOLEAN      NOT NULL DEFAULT TRUE,
    actif        BOOLEAN      NOT NULL DEFAULT TRUE,
    ordre        INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE proposition_embauche (
    id                 BIGSERIAL PRIMARY KEY,
    reference          VARCHAR(30)   NOT NULL UNIQUE,
    id_candidature     BIGINT        NOT NULL,
    id_candidat        BIGINT        NOT NULL,
    id_offre           BIGINT,
    id_demande         BIGINT        NOT NULL REFERENCES demande_recrutement(id),
    id_poste           BIGINT        NOT NULL REFERENCES poste(id),
    nom_candidat       VARCHAR(200)  NOT NULL,
    salaire_propose    NUMERIC(14,2) NOT NULL,
    horaires           VARCHAR(150)  NOT NULL,
    lieu_travail       VARCHAR(150)  NOT NULL,
    date_debut_prevue  DATE          NOT NULL,
    type_contrat       VARCHAR(10)   NOT NULL DEFAULT 'CE',
    date_limite_reponse DATE         NOT NULL,
    statut             VARCHAR(20)   NOT NULL,
    date_envoi         TIMESTAMP,
    date_reponse       TIMESTAMP,
    motif_refus        TEXT,
    motif_derogation   TEXT,
    id_employe         BIGINT        REFERENCES employe(id),
    id_proposition_precedente BIGINT REFERENCES proposition_embauche(id),
    created_at         TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT ck_proposition_statut  CHECK (statut IN ('BROUILLON','ENVOYEE','ACCEPTEE','REFUSEE','EXPIREE')),
    CONSTRAINT ck_proposition_contrat CHECK (type_contrat IN ('CE','CDD','CDI')),
    CONSTRAINT ck_proposition_salaire CHECK (salaire_propose > 0),
    CONSTRAINT ck_proposition_refus   CHECK (statut <> 'REFUSEE' OR motif_refus IS NOT NULL),
    CONSTRAINT ck_proposition_dates   CHECK (date_limite_reponse <= date_debut_prevue)
);

-- id_candidature unique parmi les propositions vivantes : une candidature refusee ou expiree
-- ne recoit jamais de seconde proposition (le module 2 la passe a REFUSEE), mais l'historique est garde.
CREATE UNIQUE INDEX ux_proposition_active
    ON proposition_embauche(id_candidature)
    WHERE statut IN ('BROUILLON','ENVOYEE','ACCEPTEE');

-- Reponses du candidat : le libelle et le caractere obligatoire sont copies
-- pour que l'historique ne change pas si la RH modifie le catalogue ensuite.
CREATE TABLE reponse_condition (
    id              BIGSERIAL PRIMARY KEY,
    id_proposition  BIGINT       NOT NULL REFERENCES proposition_embauche(id),
    id_condition    BIGINT       NOT NULL REFERENCES condition_embauche(id),
    libelle         VARCHAR(255) NOT NULL,
    obligatoire     BOOLEAN      NOT NULL,
    reponse         BOOLEAN,
    date_reponse    TIMESTAMP,
    CONSTRAINT ux_reponse_condition UNIQUE (id_proposition, id_condition)
);

CREATE SEQUENCE seq_proposition_reference START 1;

CREATE INDEX idx_proposition_statut     ON proposition_embauche(statut);
CREATE INDEX idx_proposition_demande    ON proposition_embauche(id_demande);
CREATE INDEX idx_proposition_candidat   ON proposition_embauche(id_candidat);
CREATE INDEX idx_proposition_limite     ON proposition_embauche(date_limite_reponse) WHERE statut = 'ENVOYEE';
CREATE INDEX idx_employe_statut         ON employe(statut);
CREATE INDEX idx_employe_date_embauche  ON employe(date_embauche);
CREATE INDEX idx_reponse_proposition    ON reponse_condition(id_proposition);

-- Le module 0 a prevu utilisateur.id_employe : le module 3 possede employe, il pose la cle etrangere.
ALTER TABLE utilisateur DROP CONSTRAINT IF EXISTS fk_utilisateur_employe;
ALTER TABLE utilisateur
    ADD CONSTRAINT fk_utilisateur_employe FOREIGN KEY (id_employe) REFERENCES employe(id);

-- Conditions de demonstration
INSERT INTO condition_embauche(code, libelle, obligatoire, ordre) VALUES
 ('DISPO_DATE',     'Disponible a la date de debut prevue', TRUE, 1),
 ('PERIODE_ESSAI',  'Accepte la periode d''essai (contrat d''essai)', TRUE, 2),
 ('LIEU_TRAVAIL',   'Accepte le lieu de travail propose', TRUE, 3),
 ('HORAIRES',       'Accepte les horaires de travail', TRUE, 4),
 ('PIECES_DOSSIER', 'Peut fournir les pieces du dossier (CIN, diplomes, casier judiciaire)', FALSE, 5);
