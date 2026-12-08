-- Donnees de demonstration du module 1

INSERT INTO motif_demande(code, libelle) VALUES
 ('CROISSANCE',      'Croissance de l''activite'),
 ('DEPART',          'Depart d''un employe'),
 ('NOUVEAU_PROJET',  'Nouveau projet'),
 ('REMPLACEMENT_ABSENCE', 'Remplacement d''une absence longue'),
 ('AUTRE',           'Autre');

INSERT INTO departement(code, nom, id_parent) VALUES ('DG', 'Direction Generale', NULL);
INSERT INTO departement(code, nom, id_parent) SELECT 'DSI', 'Systemes d''Information', id FROM departement WHERE code = 'DG';
INSERT INTO departement(code, nom, id_parent) SELECT 'RH',  'Ressources Humaines',    id FROM departement WHERE code = 'DG';
INSERT INTO departement(code, nom, id_parent) SELECT 'FIN', 'Finance',                id FROM departement WHERE code = 'DG';
INSERT INTO departement(code, nom, id_parent) SELECT 'COM', 'Commercial',             id FROM departement WHERE code = 'DG';

INSERT INTO poste(code, intitule, id_departement, description, salaire_min, salaire_max, effectif_autorise, statut)
SELECT 'POS-' || lpad(nextval('seq_poste_code')::text, 4, '0'), 'Developpeur Java', id,
       'Developpement des applications internes', 1500000, 3000000, 3, 'ACTIF'
FROM departement WHERE code = 'DSI';

INSERT INTO poste(code, intitule, id_departement, description, salaire_min, salaire_max, effectif_autorise, statut)
SELECT 'POS-' || lpad(nextval('seq_poste_code')::text, 4, '0'), 'Gestionnaire RH', id,
       'Administration du personnel', 1200000, 2200000, 2, 'ACTIF'
FROM departement WHERE code = 'RH';

INSERT INTO poste(code, intitule, id_departement, description, salaire_min, salaire_max, effectif_autorise, statut)
SELECT 'POS-' || lpad(nextval('seq_poste_code')::text, 4, '0'), 'Comptable', id,
       'Comptabilite generale', 1000000, 2000000, 2, 'ACTIF'
FROM departement WHERE code = 'FIN';

INSERT INTO poste(code, intitule, id_departement, description, salaire_min, salaire_max, effectif_autorise, statut)
SELECT 'POS-' || lpad(nextval('seq_poste_code')::text, 4, '0'), 'Commercial terrain', id,
       'Prospection et vente', 800000, 1800000, 4, 'ACTIF'
FROM departement WHERE code = 'COM';
