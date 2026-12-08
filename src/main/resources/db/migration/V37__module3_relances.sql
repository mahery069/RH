-- Module 3 - Relances pour les propositions
-- Ajouter un champ pour compter le nombre de relances envoyées au candidat

ALTER TABLE proposition_embauche
ADD COLUMN nb_relances INTEGER DEFAULT 0;
