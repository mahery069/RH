ALTER TABLE demande_recrutement
    ADD CONSTRAINT fk_demande_demandeur FOREIGN KEY (id_demandeur) REFERENCES utilisateur(id);