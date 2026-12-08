ALTER TABLE employe
    ADD COLUMN manager_employe_id BIGINT REFERENCES employe(id);

ALTER TABLE employe
    ADD CONSTRAINT ck_employe_manager_different
    CHECK (manager_employe_id IS NULL OR manager_employe_id <> id);

CREATE INDEX idx_employe_manager ON employe(manager_employe_id);
