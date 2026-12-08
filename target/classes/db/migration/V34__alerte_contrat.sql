CREATE TABLE alerte_contrat (
    id               BIGSERIAL PRIMARY KEY,
    id_contrat       BIGINT       NOT NULL REFERENCES contrat(id),
    jours_restants   INTEGER      NOT NULL,
    date_alerte      DATE         NOT NULL,
    message          VARCHAR(255) NOT NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT uk_alerte_contrat_contrat_jours UNIQUE (id_contrat, jours_restants)
);

CREATE INDEX idx_alerte_contrat_date ON alerte_contrat(date_alerte);
CREATE INDEX idx_alerte_contrat_contrat ON alerte_contrat(id_contrat, jours_restants);
