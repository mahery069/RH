CREATE SEQUENCE IF NOT EXISTS offre_recrutement_sequence START WITH 1 INCREMENT BY 1;

ALTER TABLE candidature ADD COLUMN IF NOT EXISTS id_cv_document BIGINT;
ALTER TABLE candidature
    ADD CONSTRAINT fk_candidature_document
        FOREIGN KEY (id_cv_document) REFERENCES document(id);

ALTER TABLE candidature
    ALTER COLUMN id_cv_document SET NOT NULL;
