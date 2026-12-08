ALTER TABLE anomalie_pointage
    DROP CONSTRAINT anomalie_pointage_type_check;

ALTER TABLE anomalie_pointage
    ADD CONSTRAINT anomalie_pointage_type_check CHECK (
        type IN ('ENTREE_SANS_SORTIE', 'SORTIE_SANS_ENTREE', 'CHEVAUCHEMENT',
                 'DUREE_EXCESSIVE', 'POINTAGE_JOUR_REPOS', 'ABSENCE_NON_JUSTIFIEE',
                 'HORS_ZONE', 'APPAREIL_INCONNU', 'SCAN_TROP_RAPIDE',
                 'AUTO_CLOTURE_SORTIE_OUBLIEE', 'RETARD_RECURRENT')
    );
