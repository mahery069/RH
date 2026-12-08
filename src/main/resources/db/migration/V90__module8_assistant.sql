CREATE TABLE conversation_ia (
    id BIGSERIAL PRIMARY KEY,
    id_utilisateur BIGINT NOT NULL REFERENCES utilisateur(id),
    titre VARCHAR(200) NOT NULL,
    date_creation TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_conversation_ia_utilisateur_date
    ON conversation_ia(id_utilisateur, date_creation DESC);

CREATE TABLE message_ia (
    id BIGSERIAL PRIMARY KEY,
    id_conversation BIGINT NOT NULL REFERENCES conversation_ia(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL CHECK (role IN ('USER', 'ASSISTANT', 'TOOL')),
    contenu TEXT NOT NULL,
    nom_outil VARCHAR(100),
    date_heure TIMESTAMP NOT NULL DEFAULT now(),
    duree_ms BIGINT,
    statut VARCHAR(20) NOT NULL
);

CREATE INDEX idx_message_ia_conversation_date ON message_ia(id_conversation, date_heure);

CREATE TABLE appel_ia (
    id BIGSERIAL PRIMARY KEY,
    id_utilisateur BIGINT NOT NULL REFERENCES utilisateur(id),
    fonctionnalite VARCHAR(100) NOT NULL,
    duree_ms BIGINT NOT NULL,
    tokens_entree INTEGER,
    tokens_sortie INTEGER,
    statut VARCHAR(30) NOT NULL CHECK (statut IN ('OK', 'ERREUR', 'TIMEOUT', 'CIRCUIT_OUVERT', 'REFUSE')),
    date_heure TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE document_genere (
    id BIGSERIAL PRIMARY KEY,
    id_employe BIGINT REFERENCES employe(id),
    type VARCHAR(40) NOT NULL CHECK (type IN ('ATTESTATION_TRAVAIL', 'LETTRE_BIENVENUE', 'COURRIER_REFUS', 'AUTRE')),
    contenu_html TEXT NOT NULL,
    id_document BIGINT REFERENCES document(id),
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('BROUILLON', 'VALIDE')),
    genere_par BIGINT NOT NULL REFERENCES utilisateur(id),
    date_creation TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE briefing_manager (
    id BIGSERIAL PRIMARY KEY,
    id_manager BIGINT NOT NULL REFERENCES utilisateur(id),
    semaine DATE NOT NULL,
    contenu TEXT NOT NULL,
    source VARCHAR(20) NOT NULL CHECK (source IN ('IA', 'MODELE')),
    date_creation TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uk_briefing_manager_semaine UNIQUE (id_manager, semaine)
);
