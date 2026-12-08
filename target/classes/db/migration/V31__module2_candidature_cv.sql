-- Correctif de cohérence BDD/M2 : ajout du nom de CV sur la candidature
ALTER TABLE candidature ADD COLUMN IF NOT EXISTS cv_nom VARCHAR(255);
