-- Configuration des congés : 2,5 jours par mois
-- Acquisition mensuelle pour le congé payé standard

-- Mettre à jour les droits de congé existants pour le congé payé (CP)
-- à 2,5 jours par période (mois)
UPDATE droit_conge
SET jours_par_periode = 2.5,
    updated_at = now()
WHERE id_type_conge = (SELECT id FROM type_conge WHERE code = 'CP');

-- Si aucun droit existe pour le CP avec les types de contrat, créer des droits par défaut
-- pour chaque type de contrat actif
INSERT INTO droit_conge (id_type_contrat, id_type_conge, jours_par_periode, created_at, updated_at)
SELECT tc.id, t.id, 2.5, now(), now()
FROM type_conge t
CROSS JOIN type_contrat tc
WHERE t.code = 'CP'
AND NOT EXISTS (
    SELECT 1 FROM droit_conge dc
    WHERE dc.id_type_contrat = tc.id AND dc.id_type_conge = t.id
);
