CREATE TABLE historique_statut_employe (
    id BIGSERIAL PRIMARY KEY,
    id_employe BIGINT NOT NULL REFERENCES employe(id),
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('ACTIF', 'INACTIF', 'SORTI')),
    date_debut DATE NOT NULL,
    date_fin DATE,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),
    CHECK (date_fin IS NULL OR date_fin >= date_debut)
);

CREATE INDEX idx_historique_statut_employe_date
    ON historique_statut_employe(id_employe, date_debut DESC, date_fin);

INSERT INTO historique_statut_employe (id_employe, statut, date_debut)
SELECT id, statut, current_date
FROM employe;

CREATE TABLE historique_manager_employe (
    id BIGSERIAL PRIMARY KEY,
    id_employe BIGINT NOT NULL REFERENCES employe(id),
    id_manager BIGINT REFERENCES employe(id),
    date_debut DATE NOT NULL,
    date_fin DATE,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),
    CHECK (date_fin IS NULL OR date_fin >= date_debut)
);

CREATE INDEX idx_historique_manager_employe_date
    ON historique_manager_employe(id_employe, date_debut DESC, date_fin);

INSERT INTO historique_manager_employe (id_employe, id_manager, date_debut)
SELECT id, manager_employe_id, current_date
FROM employe;
