-- Script de données de test pour le module 7 (Congés et absences)
-- Compatible avec le schéma réel du projet RH.

-- 1) Types de congés
INSERT INTO type_conge (code, libelle, deduit_solde, auto_approbation, preavis_jours, created_at, updated_at)
SELECT v.code, v.libelle, v.deduit_solde, v.auto_approbation, v.preavis_jours, NOW(), NOW()
FROM (
    VALUES
        ('CP', 'Congé Payé', true, true, 2),
        ('MALADIE', 'Arrêt Maladie', true, false, 0),
        ('SS', 'Congé Sans Solde', false, false, 7),
        ('RTT', 'Réduction du Temps de Travail', true, true, 2),
        ('FORMATION', 'Congé Formation', true, false, 15),
        ('FAMILIAL', 'Événement Familial', true, true, 1),
        ('MATERNITE', 'Congé maternité', false, false, 30),
        ('AUTH', 'Autorisation absence', false, true, 1)
) AS v(code, libelle, deduit_solde, auto_approbation, preavis_jours)
WHERE NOT EXISTS (
    SELECT 1 FROM type_conge tc WHERE tc.code = v.code


);

-- 2) Types de contrat du projet
INSERT INTO type_contrat (code, libelle, a_date_fin, created_at, updated_at)
SELECT v.code, v.libelle, v.a_date_fin, NOW(), NOW()
FROM (
    VALUES
        ('CE', 'Contrat d''essai', true),
        ('CDD', 'Contrat à durée déterminée', true),
        ('CDI', 'Contrat à durée indéterminée', false)
) AS v(code, libelle, a_date_fin)
WHERE NOT EXISTS (
    SELECT 1 FROM type_contrat tc WHERE tc.code = v.code
);

-- 3) Droits de congés par type de contrat
INSERT INTO droit_conge (id_type_contrat, id_type_conge, jours_par_periode, created_at, updated_at)
SELECT tc.id, t.id, 2.5, NOW(), NOW()
FROM type_contrat tc
JOIN type_conge t ON t.code = 'CP'
WHERE tc.code IN ('CE', 'CDD', 'CDI')
AND NOT EXISTS (
    SELECT 1
    FROM droit_conge dc
    WHERE dc.id_type_contrat = tc.id
      AND dc.id_type_conge = t.id
);

INSERT INTO droit_conge (id_type_contrat, id_type_conge, jours_par_periode, created_at, updated_at)
SELECT tc.id, t.id, 1.0, NOW(), NOW()
FROM type_contrat tc
JOIN type_conge t ON t.code = 'RTT'
WHERE tc.code = 'CDI'
AND NOT EXISTS (
    SELECT 1
    FROM droit_conge dc
    WHERE dc.id_type_contrat = tc.id
      AND dc.id_type_conge = t.id
);

-- 4) Employés de test
INSERT INTO employe (matricule, nom, prenom, email, date_naissance, date_embauche, statut, manager_employe_id, created_at, updated_at)
SELECT v.matricule, v.nom, v.prenom, v.email, v.date_naissance::date, v.date_embauche::date, v.statut, v.manager_employe_id, NOW(), NOW()
FROM (
    VALUES
        ('MGR001', 'Rakoto', 'Jean', 'jean.rakoto@example.com', '1985-05-15', '2020-01-15', 'ACTIF', NULL::bigint),
        ('EMP001', 'Rasoa', 'Marie', 'raoliarisoalarissa.h@gmail.com', '1990-03-20', '2021-03-01', 'ACTIF', NULL::bigint),
        ('EMP002', 'Randria', 'Paul', 'nyavosedraniaina@gmail.com', '1992-07-10', '2021-06-15', 'ACTIF', NULL::bigint),
        ('EMP003', 'Rabe', 'Sophie', 'sophie.rabe@example.com', '1991-11-25', '2022-01-10', 'ACTIF', NULL::bigint),
        ('MGR002', 'Andriamanitra', 'Marc', 'marc.andriamanitra@example.com', '1980-08-30', '2018-09-01', 'ACTIF', NULL::bigint),
        ('EMP004', 'Rasoamanana', 'Lucie', 'lucie.rasoamanana@example.com', '1993-04-12', '2022-02-20', 'ACTIF', NULL::bigint),
        ('EMP005', 'Rakotomavo', 'David', 'david.rakotomavo@example.com', '1989-09-18', '2021-08-01', 'ACTIF', NULL::bigint)
) AS v(matricule, nom, prenom, email, date_naissance, date_embauche, statut, manager_employe_id)
WHERE NOT EXISTS (
    SELECT 1 FROM employe e WHERE e.matricule = v.matricule
);

UPDATE employe e
SET manager_employe_id = (SELECT id FROM employe WHERE matricule = 'MGR001')
WHERE e.matricule IN ('EMP001', 'EMP002', 'EMP003');

UPDATE employe e
SET manager_employe_id = (SELECT id FROM employe WHERE matricule = 'MGR002')
WHERE e.matricule IN ('EMP004', 'EMP005');

-- 5) Utilisateurs de test
INSERT INTO utilisateur (login, mot_de_passe_hash, id_role, actif, id_employe, created_at, updated_at)
SELECT v.login, v.mot_de_passe_hash, r.id, true, e.id, NOW(), NOW()
FROM (
    VALUES
        ('rh', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('manager1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('manager2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('employe1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('employe2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('employe3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('employe4', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH'),
        ('employe5', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH')
) AS v(login, mot_de_passe_hash)
JOIN role r ON r.code = CASE
    WHEN v.login = 'rh' THEN 'RH'
    WHEN v.login IN ('manager1', 'manager2') THEN 'MANAGER'
    ELSE 'EMPLOYE'
END
JOIN employe e ON e.matricule = CASE
    WHEN v.login = 'rh' THEN 'MGR001'
    WHEN v.login = 'manager1' THEN 'MGR001'
    WHEN v.login = 'manager2' THEN 'MGR002'
    WHEN v.login = 'employe1' THEN 'EMP001'
    WHEN v.login = 'employe2' THEN 'EMP002'
    WHEN v.login = 'employe3' THEN 'EMP003'
    WHEN v.login = 'employe4' THEN 'EMP004'
    WHEN v.login = 'employe5' THEN 'EMP005'
END
WHERE NOT EXISTS (
    SELECT 1 FROM utilisateur u WHERE u.login = v.login
);

-- 6) Soldes de congés (année 2026)
INSERT INTO solde_conge (id_employe, id_type_conge, annee, solde_initial, solde_actuel, report_max_jours, created_at, updated_at)
SELECT e.id, t.id, 2026, v.solde_initial, v.solde_actuel, 0, NOW(), NOW()
FROM (
    VALUES
        ('EMP001', 30.0, 25.0),
        ('EMP002', 27.5, 25.5),
        ('EMP003', 25.0, 25.0),
        ('EMP004', 20.0, 20.0),
        ('EMP005', 22.5, 19.5)
) AS v(matricule, solde_initial, solde_actuel)
JOIN employe e ON e.matricule = v.matricule
JOIN type_conge t ON t.code = 'CP'
WHERE NOT EXISTS (
    SELECT 1
    FROM solde_conge s
    WHERE s.id_employe = e.id
      AND s.id_type_conge = t.id
      AND s.annee = 2026
);

-- 7) Demandes de congés (FIFO / validation)
INSERT INTO demande_conge (
    id_employe,
    id_type_conge,
    date_debut,
    demi_debut,
    date_fin,
    demi_fin,
    nb_jours,
    motif,
    motifs_auto,
    statut,
    date_creation,
    created_at,
    updated_at
)
SELECT e.id, t.id, v.date_debut::date, false, v.date_fin::date, false, v.nb_jours, v.motif, v.motifs_auto, v.statut, v.date_creation::date, NOW(), NOW()
FROM (
    VALUES
        ('EMP001', '2026-11-15', '2026-11-25', 9.0, 'Vacances famille', 'Auto-approuvé: solde suffisant; remplacement disponible; taux équipe OK', 'APPROUVEE', '2026-11-01'),
        ('EMP002', '2026-11-20', '2026-11-24', 5.0, 'Vacances personnelles', 'Demandes concurrentes plus anciennes en attente: Marie Rasoa (2026-11-01)', 'VALIDEE_MANAGER', '2026-11-05'),
        ('EMP003', '2026-12-01', '2026-12-03', 3.0, 'Raison personnelle', '', 'SOUMISE', '2026-11-10'),
        ('EMP004', '2026-12-15', '2026-12-21', 7.0, 'Fêtes de fin d''année', '', 'SOUMISE', '2026-11-08'),
        ('EMP005', '2026-12-10', '2026-12-11', 2.0, 'Rapide', 'Refusé par manager: période critique', 'REFUSEE', '2026-11-02')
) AS v(matricule, date_debut, date_fin, nb_jours, motif, motifs_auto, statut, date_creation)
JOIN employe e ON e.matricule = v.matricule
JOIN type_conge t ON t.code = 'CP'
WHERE NOT EXISTS (
    SELECT 1
    FROM demande_conge d
    WHERE d.id_employe = e.id
      AND d.id_type_conge = t.id
      AND d.date_debut = v.date_debut::date
      AND d.date_fin = v.date_fin::date
);

-- 8) Validations de congés
INSERT INTO validation_conge (id_demande, etape, id_validateur, decision, automatique, commentaire, date_decision, created_at)
SELECT d.id, 'RH', u.id, 'APPROUVEE', true, 'Auto-approuvé par système', NOW(), NOW()
FROM demande_conge d
JOIN employe e ON e.id = d.id_employe
JOIN utilisateur u ON u.login = 'rh'
JOIN type_conge t ON t.id = d.id_type_conge
WHERE e.matricule = 'EMP001'
  AND d.statut = 'APPROUVEE'
  AND t.code = 'CP'
  AND NOT EXISTS (
      SELECT 1
      FROM validation_conge vc
      WHERE vc.id_demande = d.id
        AND vc.etape = 'RH'
  );

INSERT INTO validation_conge (id_demande, etape, id_validateur, decision, automatique, commentaire, date_decision, created_at)
SELECT d.id, 'MANAGER', u.id, 'APPROUVEE', false, 'Validé par manager', NOW(), NOW()
FROM demande_conge d
JOIN employe e ON e.id = d.id_employe
JOIN utilisateur u ON u.login = 'manager1'
JOIN type_conge t ON t.id = d.id_type_conge
WHERE e.matricule = 'EMP002'
  AND d.statut = 'VALIDEE_MANAGER'
  AND t.code = 'CP'
  AND NOT EXISTS (
      SELECT 1
      FROM validation_conge vc
      WHERE vc.id_demande = d.id
        AND vc.etape = 'MANAGER'
  );

INSERT INTO validation_conge (id_demande, etape, id_validateur, decision, automatique, commentaire, date_decision, created_at)
SELECT d.id, 'MANAGER', u.id, 'REFUSEE', false, 'Période critique pour le projet', NOW(), NOW()
FROM demande_conge d
JOIN employe e ON e.id = d.id_employe
JOIN utilisateur u ON u.login = 'manager2'
JOIN type_conge t ON t.id = d.id_type_conge
WHERE e.matricule = 'EMP005'
  AND d.statut = 'REFUSEE'
  AND t.code = 'CP'
  AND NOT EXISTS (
      SELECT 1
      FROM validation_conge vc
      WHERE vc.id_demande = d.id
        AND vc.etape = 'MANAGER'
  );

-- 9) Remplaçants
INSERT INTO remplacant (id_employe_remplace, id_employe_remplacant, date_debut, date_fin, id_demande_conge, accepte, commentaire, created_at, updated_at)
SELECT e1.id, e2.id, d.date_debut, d.date_fin, d.id, true, 'Remplacement confirmé', NOW(), NOW()
FROM demande_conge d
JOIN employe e1 ON e1.id = d.id_employe
JOIN employe e2 ON e2.matricule = 'EMP002'
JOIN type_conge t ON t.id = d.id_type_conge
WHERE e1.matricule = 'EMP001'
  AND d.statut = 'APPROUVEE'
  AND t.code = 'CP'
  AND NOT EXISTS (
      SELECT 1
      FROM remplacant r
      WHERE r.id_demande_conge = d.id
  );

-- 10) Périodes de blocage
INSERT INTO periode_blocage_conge (date_debut, date_fin, motif, actif, created_at, updated_at)
SELECT v.date_debut::date, v.date_fin::date, v.motif, true, NOW(), NOW()
FROM (
    VALUES ('2026-12-15', '2026-12-31', 'Fermeture annuelle - priorité aux présents')
) AS v(date_debut, date_fin, motif)
WHERE NOT EXISTS (
    SELECT 1
    FROM periode_blocage_conge p
    WHERE p.date_debut = v.date_debut::date
      AND p.date_fin = v.date_fin::date
);

-- 11) Journal d'audit (journal_mouvement)
INSERT INTO journal_mouvement (entite, id_entite, action, ancien_etat, nouvel_etat, id_utilisateur, date_heure, commentaire)
SELECT 'SOLDE_CONGE', s.id, 'ACQUISITION', '0', '30.0', u.id, NOW(), 'Acquisition mensuelle Nov 2026'
FROM solde_conge s
JOIN employe e ON e.id = s.id_employe
JOIN utilisateur u ON u.login = 'rh'
JOIN type_conge t ON t.id = s.id_type_conge
WHERE e.matricule = 'EMP001'
  AND s.annee = 2026
  AND t.code = 'CP'
  AND NOT EXISTS (
      SELECT 1
      FROM journal_mouvement j
      WHERE j.entite = 'SOLDE_CONGE'
        AND j.id_entite = s.id
        AND j.action = 'ACQUISITION'
  );

INSERT INTO journal_mouvement (entite, id_entite, action, ancien_etat, nouvel_etat, id_utilisateur, date_heure, commentaire)
SELECT 'DEMANDE_CONGE', d.id, 'SOMISSION', 'SOUMISE', 'APPROUVEE', u.id, NOW(), 'Demande soumise et auto-approuvée'
FROM demande_conge d
JOIN employe e ON e.id = d.id_employe
JOIN utilisateur u ON u.login = 'rh'
JOIN type_conge t ON t.id = d.id_type_conge
WHERE e.matricule = 'EMP001'
  AND d.statut = 'APPROUVEE'
  AND t.code = 'CP'
  AND NOT EXISTS (
      SELECT 1
      FROM journal_mouvement j
      WHERE j.entite = 'DEMANDE_CONGE'
        AND j.id_entite = d.id
        AND j.action = 'SOMISSION'
  );

-- 12) Vérification rapide des données clés
SELECT 'type_conge' AS table_name, COUNT(*) AS total FROM type_conge
UNION ALL
SELECT 'type_contrat', COUNT(*) FROM type_contrat
UNION ALL
SELECT 'employe', COUNT(*) FROM employe
UNION ALL
SELECT 'utilisateur', COUNT(*) FROM utilisateur
UNION ALL
SELECT 'solde_conge', COUNT(*) FROM solde_conge
UNION ALL
SELECT 'demande_conge', COUNT(*) FROM demande_conge
UNION ALL
SELECT 'validation_conge', COUNT(*) FROM validation_conge
UNION ALL
SELECT 'remplacant', COUNT(*) FROM remplacant
UNION ALL
SELECT 'periode_blocage_conge', COUNT(*) FROM periode_blocage_conge;
