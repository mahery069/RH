-- =====================================================================
-- DONNEES DE TEST : workflow proposition d'embauche + envoi d'e-mails
-- Base PostgreSQL "rh". Script rejouable (ON CONFLICT DO NOTHING).
--
-- ATTENTION : les candidats ont de vraies adresses e-mail.
-- Chaque envoi / acceptation / refus / expiration leur envoie un vrai message.
-- =====================================================================

BEGIN;

-- 1. Departements de test
INSERT INTO departement(code, nom) VALUES
    ('TEST-DSI', 'TEST - Informatique'),
    ('TEST-FIN', 'TEST - Finance')
ON CONFLICT (code) DO NOTHING;

-- 2. Postes de test
INSERT INTO poste(code, intitule, id_departement, description, salaire_min, salaire_max, effectif_autorise, statut)
SELECT 'POS-TEST-01', 'Developpeur Web', id, 'Developpement web (test)', 1500000, 3000000, 3, 'ACTIF'
FROM departement WHERE code = 'TEST-DSI'
ON CONFLICT (code) DO NOTHING;

INSERT INTO poste(code, intitule, id_departement, description, salaire_min, salaire_max, effectif_autorise, statut)
SELECT 'POS-TEST-02', 'Comptable', id, 'Comptabilite generale (test)', 1000000, 2000000, 2, 'ACTIF'
FROM departement WHERE code = 'TEST-FIN'
ON CONFLICT (code) DO NOTHING;

-- 3. Demandes de recrutement LANCEES (condition pour faire une proposition)
--    Le demandeur est le premier utilisateur existant de la base.
INSERT INTO demande_recrutement(reference, type, id_poste, id_departement, effectif_demande, id_motif,
                                commentaire_motif, budget_propose, date_souhaitee, id_demandeur, statut)
SELECT 'DEM-TEST-001', 'CREATION', p.id, p.id_departement, 2,
       (SELECT id FROM motif_demande WHERE code = 'CROISSANCE'),
       'Demande de test', 2500000, CURRENT_DATE + 30,
       (SELECT id FROM utilisateur ORDER BY id LIMIT 1), 'LANCEE'
FROM poste p WHERE p.code = 'POS-TEST-01'
ON CONFLICT (reference) DO NOTHING;

INSERT INTO demande_recrutement(reference, type, id_poste, id_departement, effectif_demande, id_motif,
                                commentaire_motif, budget_propose, date_souhaitee, id_demandeur, statut)
SELECT 'DEM-TEST-002', 'CREATION', p.id, p.id_departement, 1,
       (SELECT id FROM motif_demande WHERE code = 'CROISSANCE'),
       'Demande de test', 1800000, CURRENT_DATE + 30,
       (SELECT id FROM utilisateur ORDER BY id LIMIT 1), 'LANCEE'
FROM poste p WHERE p.code = 'POS-TEST-02'
ON CONFLICT (reference) DO NOTHING;

-- 4. Offres publiees
INSERT INTO offre_recrutement(id_demande, reference, intitule, description, lieu, date_publication, statut)
SELECT d.id, 'OFF-TEST-001', 'Developpeur Web', 'Offre de test', 'Antananarivo', CURRENT_DATE - 10, 'PUBLIEE'
FROM demande_recrutement d WHERE d.reference = 'DEM-TEST-001'
ON CONFLICT DO NOTHING;

INSERT INTO offre_recrutement(id_demande, reference, intitule, description, lieu, date_publication, statut)
SELECT d.id, 'OFF-TEST-002', 'Comptable', 'Offre de test', 'Antananarivo', CURRENT_DATE - 10, 'PUBLIEE'
FROM demande_recrutement d WHERE d.reference = 'DEM-TEST-002'
ON CONFLICT DO NOTHING;

-- 5. Candidats
INSERT INTO candidat(reference, nom, prenom, email, telephone, date_naissance, adresse) VALUES
    ('CAND-TEST-01', 'Rakoto',       'Jean',   'todisoaasandria@gmail.com',  '034 00 000 01', '1995-03-12', 'Analakely, Antananarivo'),
    ('CAND-TEST-02', 'Rasoa',        'Hanta',  'maheryrak1997@gmail.com', '034 00 000 02', '1997-07-25', 'Ivandry, Antananarivo'),
    ('CAND-TEST-03', 'Randria',      'Fara',   'miangolarandriamiadana@gmail.com',  '034 00 000 03', '1996-11-02', 'Ankorondrano, Antananarivo'),
    ('CAND-TEST-04', 'Rabe',         'Tiana',  'raoliarioalarissa.h@gmail.com', '034 00 000 04', '1993-01-30', 'Ambohijatovo, Antananarivo'),
    ('CAND-TEST-05', 'Rakotomalala', 'Nirina', NULL,                              '034 00 000 05', '1994-05-18', 'Isotry, Antananarivo'),
    ('CAND-TEST-06', 'Andry',        'Lova',   'nyavosedraniaina@gmail.com',  '034 00 000 06', '1998-09-09', 'Itaosy, Antananarivo')
ON CONFLICT (reference) DO UPDATE SET email = EXCLUDED.email;

-- 6. Evaluateurs pour les entretiens
INSERT INTO evaluateur(nom, prenom, email, role) VALUES
    ('Rasoa', 'Marie', 'marie.rasoa@example.com', 'TECHNIQUE'),
    ('Rakoto', 'Jean', 'jean.rakoto@example.com', 'RH'),
    ('Randria', 'Paul', 'paul.randria@example.com', 'MANAGER')
ON CONFLICT (email) DO NOTHING;

-- 7. Entretiens pour les candidatures retenues
INSERT INTO entretien(id_candidature, date_entretien, lieu, statut)
SELECT ca.id, CURRENT_DATE + 1, 'Salle de réunion A', 'PLANIFIE'
FROM candidature ca
JOIN candidat c ON c.id = ca.id_candidat
WHERE c.reference = 'CAND-TEST-01'
ON CONFLICT DO NOTHING;

INSERT INTO entretien(id_candidature, date_entretien, lieu, statut)
SELECT ca.id, CURRENT_DATE + 2, 'Salle de réunion B', 'PLANIFIE'
FROM candidature ca
JOIN candidat c ON c.id = ca.id_candidat
WHERE c.reference = 'CAND-TEST-02'
ON CONFLICT DO NOTHING;

-- 8. Evaluations pour les entretiens
INSERT INTO evaluation(id_entretien, id_evaluateur, note, commentaire)
SELECT e.id, ev.id, 15.5, 'Candidat motivé avec de bonnes compétences techniques'
FROM entretien e
JOIN candidature ca ON ca.id = e.id_candidature
JOIN candidat c ON c.id = ca.id_candidat
CROSS JOIN (SELECT id FROM evaluateur WHERE email = 'marie.rasoa@example.com' LIMIT 1) ev
WHERE c.reference = 'CAND-TEST-01'
ON CONFLICT DO NOTHING;

INSERT INTO evaluation(id_entretien, id_evaluateur, note, commentaire)
SELECT e.id, ev.id, 14.0, 'Bonne communication, expérience pertinente'
FROM entretien e
JOIN candidature ca ON ca.id = e.id_candidature
JOIN candidat c ON c.id = ca.id_candidat
CROSS JOIN (SELECT id FROM evaluateur WHERE email = 'jean.rakoto@example.com' LIMIT 1) ev
WHERE c.reference = 'CAND-TEST-02'
ON CONFLICT DO NOTHING;

-- 9. Candidatures
--    RETENUE        -> apparait dans "candidatures sans proposition" (/propositions)
--    LISTE_ATTENTE  -> sert au bouton "candidat suivant" apres un refus
--    EN_ATTENTE     -> ne doit PAS apparaitre dans les propositions
INSERT INTO candidature(id_offre, id_candidat, date_candidature, statut)
SELECT o.id, c.id, now() - (x.jours || ' days')::interval, x.statut
FROM (VALUES
        ('OFF-TEST-001', 'CAND-TEST-01', 'RETENUE',       9),
        ('OFF-TEST-001', 'CAND-TEST-02', 'RETENUE',       8),
        ('OFF-TEST-001', 'CAND-TEST-03', 'LISTE_ATTENTE', 7),
        ('OFF-TEST-002', 'CAND-TEST-04', 'RETENUE',       6),
        ('OFF-TEST-002', 'CAND-TEST-05', 'RETENUE',       5),
        ('OFF-TEST-002', 'CAND-TEST-06', 'EN_ATTENTE',    4)
     ) AS x(offre, cand, statut, jours)
JOIN offre_recrutement o ON o.reference = x.offre
JOIN candidat c          ON c.reference = x.cand
ON CONFLICT DO NOTHING;

COMMIT;

-- Verification
SELECT ca.id AS id_candidature, c.prenom || ' ' || c.nom AS candidat, c.email,
       o.reference AS offre, ca.statut
FROM candidature ca
JOIN candidat c          ON c.id = ca.id_candidat
JOIN offre_recrutement o ON o.id = ca.id_offre
WHERE c.reference LIKE 'CAND-TEST-%'
ORDER BY ca.id;
