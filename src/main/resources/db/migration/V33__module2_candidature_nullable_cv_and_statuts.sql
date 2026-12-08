-- MODULE 2 : remise en conformité des statuts et du CV candidat

ALTER TABLE candidature
    ALTER COLUMN id_cv_document DROP NOT NULL;

ALTER TABLE candidature
    DROP CONSTRAINT IF EXISTS ck_candidature_statut;

ALTER TABLE candidature
    ADD CONSTRAINT ck_candidature_statut
        CHECK (statut IN (
            'EN_ATTENTE',
            'PRESELECTIONNEE',
            'RETENUE',
            'LISTE_ATTENTE',
            'PROPOSITION_ENVOYEE',
            'ACCEPTEE',
            'REFUSEE',
            'ECARTEE',
            'CLOTUREE'
        ));
