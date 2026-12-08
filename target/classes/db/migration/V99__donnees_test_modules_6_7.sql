-- Données de test pour les modules 6 (Temps de travail) et 7 (Congés)

-- Pointages de test pour l'employé Jean Rakoto (id=2)
-- Pointages du mois de novembre 2026
INSERT INTO pointage (id_employe, date_pointage, heure_entree, heure_sortie, source, mode, statut, a_verifier, commentaire, created_at, updated_at) VALUES
-- Semaine 1 (1-7 novembre)
(2, '2026-11-03', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-04', '08:15:00', '17:45:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-05', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-06', '08:30:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', true, 'Saisie test - retard', NOW(), NOW()),
(2, '2026-11-07', '08:00:00', '17:00:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),

-- Semaine 2 (8-14 novembre)
(2, '2026-11-10', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-11', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-12', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-13', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-14', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),

-- Semaine 3 (15-21 novembre) - avec une absence (conge)
(2, '2026-11-17', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-18', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
-- 19-20 novembre : congé (pas de pointage)
(2, '2026-11-21', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),

-- Semaine 4 (22-28 novembre)
(2, '2026-11-24', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-25', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-26', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-27', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW()),
(2, '2026-11-28', '08:00:00', '17:30:00', 'MANUEL', 'MANUEL', 'VALIDE', false, 'Saisie test', NOW(), NOW());

-- Solde de congé initial pour Jean Rakoto (augmenté pour permettre les tests)
INSERT INTO solde_conge (id_employe, id_type_conge, annee, solde_initial, solde_actuel, report_max_jours, created_at, updated_at) VALUES
(2, 1, 2026, 25.0, 25.0, 0, NOW(), NOW())
ON CONFLICT (id_employe, id_type_conge, annee) 
DO UPDATE SET solde_initial = 25.0, solde_actuel = 25.0, updated_at = NOW();

-- Demande de congé de test pour Jean Rakoto (19-20 novembre)
INSERT INTO demande_conge (id_employe, id_type_conge, date_debut, date_fin, nb_jours, statut, date_creation, motif, created_at, updated_at) VALUES
(2, 1, '2026-11-19', '2026-11-20', 2.0, 'APPROUVEE', '2026-11-01', 'Congé personnel test', NOW(), NOW());

-- Demande de congé en attente pour tester l'approbation automatique (déplacée en janvier 2027)
INSERT INTO demande_conge (id_employe, id_type_conge, date_debut, date_fin, nb_jours, statut, date_creation, motif, created_at, updated_at) VALUES
(2, 1, '2027-01-15', '2027-01-17', 3.0, 'SOUMISE', '2026-11-09', 'Congé de debut d''annee', NOW(), NOW());
