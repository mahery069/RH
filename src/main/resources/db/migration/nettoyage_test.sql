-- =====================================================================
-- NETTOYAGE : supprime toutes les donnees creees par donnees_test.sql,
-- y compris les propositions, employes, contrats, affectations et
-- onboardings generes pendant les tests.
-- Le journal_mouvement n'est pas touche (il est protege contre la suppression).
-- =====================================================================

BEGIN;

CREATE TEMP TABLE t_cand ON COMMIT DROP AS
    SELECT id FROM candidat WHERE reference LIKE 'CAND-TEST-%';
CREATE TEMP TABLE t_dem ON COMMIT DROP AS
    SELECT id FROM demande_recrutement WHERE reference LIKE 'DEM-TEST-%';
CREATE TEMP TABLE t_emp ON COMMIT DROP AS
    SELECT id FROM employe WHERE id_candidat IN (SELECT id FROM t_cand)
    UNION
    SELECT id_employe FROM proposition_embauche
    WHERE id_demande IN (SELECT id FROM t_dem) AND id_employe IS NOT NULL;

-- Propositions et reponses aux conditions
DELETE FROM reponse_condition
WHERE id_proposition IN (SELECT id FROM proposition_embauche WHERE id_demande IN (SELECT id FROM t_dem));
UPDATE proposition_embauche SET id_proposition_precedente = NULL WHERE id_demande IN (SELECT id FROM t_dem);
DELETE FROM proposition_embauche WHERE id_demande IN (SELECT id FROM t_dem);

-- Employes crees lors des acceptations
UPDATE utilisateur SET id_employe = NULL WHERE id_employe IN (SELECT id FROM t_emp);
DELETE FROM onboarding_tache WHERE id_onboarding IN (SELECT id FROM onboarding WHERE id_employe IN (SELECT id FROM t_emp));
DELETE FROM onboarding  WHERE id_employe IN (SELECT id FROM t_emp);
DELETE FROM affectation WHERE id_employe IN (SELECT id FROM t_emp);
DELETE FROM alerte_contrat WHERE id_contrat IN (SELECT id FROM contrat WHERE id_employe IN (SELECT id FROM t_emp));
UPDATE contrat SET id_contrat_precedent = NULL WHERE id_employe IN (SELECT id FROM t_emp);
DELETE FROM contrat WHERE id_employe IN (SELECT id FROM t_emp);
DELETE FROM employe WHERE id IN (SELECT id FROM t_emp);

-- Recrutement
DELETE FROM evaluation WHERE id_entretien IN (
    SELECT e.id FROM entretien e JOIN candidature ca ON ca.id = e.id_candidature
    WHERE ca.id_candidat IN (SELECT id FROM t_cand));
DELETE FROM entretien WHERE id_candidature IN (SELECT id FROM candidature WHERE id_candidat IN (SELECT id FROM t_cand));
DELETE FROM candidature WHERE id_candidat IN (SELECT id FROM t_cand);
DELETE FROM candidat WHERE id IN (SELECT id FROM t_cand);
DELETE FROM offre_recrutement WHERE reference LIKE 'OFF-TEST-%';

-- Besoin
DELETE FROM validation WHERE id_demande IN (SELECT id FROM t_dem);
DELETE FROM demande_recrutement WHERE id IN (SELECT id FROM t_dem);
DELETE FROM poste WHERE code LIKE 'POS-TEST-%';
DELETE FROM departement WHERE code LIKE 'TEST-%';

COMMIT;
