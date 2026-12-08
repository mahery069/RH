ALTER TABLE demande_conge
    ADD COLUMN date_rappel_manager TIMESTAMP,
    ADD COLUMN date_rappel_rh TIMESTAMP,
    ADD COLUMN date_escalade_rh TIMESTAMP;
