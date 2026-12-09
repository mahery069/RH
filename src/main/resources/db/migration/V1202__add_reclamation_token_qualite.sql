-- Ajout des colonnes pour WOW 3bis : lien réponse sécurisé + note qualité
ALTER TABLE reclamation
    ADD COLUMN IF NOT EXISTS reponse_token VARCHAR(200),
    ADD COLUMN IF NOT EXISTS reponse_token_expire TIMESTAMP,
    ADD COLUMN IF NOT EXISTS qualite_score_fournisseur NUMERIC(5,2);

-- Index pour recherche par token
CREATE INDEX IF NOT EXISTS idx_reclamation_reponse_token ON reclamation(reponse_token);