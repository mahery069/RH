UPDATE habilitation_dossier
SET niveau = 'ECRITURE', updated_at = now()
WHERE role = 'EMPLOYE' AND rubrique = 'DOCUMENTS';

INSERT INTO type_document_admin
    (code, libelle, obligatoire, duree_validite_mois, confidentiel)
SELECT 'PIECE_IDENTITE', 'Pièce d''identité', TRUE, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM type_document_admin WHERE code = 'PIECE_IDENTITE');

INSERT INTO type_document_admin
    (code, libelle, obligatoire, duree_validite_mois, confidentiel)
SELECT 'JUSTIFICATIF_DOMICILE', 'Justificatif de domicile', FALSE, 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM type_document_admin WHERE code = 'JUSTIFICATIF_DOMICILE');

INSERT INTO type_document_admin
    (code, libelle, obligatoire, duree_validite_mois, confidentiel)
SELECT 'RIB', 'Relevé d''identité bancaire', FALSE, NULL, TRUE
WHERE NOT EXISTS (SELECT 1 FROM type_document_admin WHERE code = 'RIB');

INSERT INTO type_document_admin
    (code, libelle, obligatoire, duree_validite_mois, confidentiel)
SELECT 'DIPLOME', 'Diplôme', FALSE, NULL, FALSE
WHERE NOT EXISTS (SELECT 1 FROM type_document_admin WHERE code = 'DIPLOME');

INSERT INTO type_document_admin
    (code, libelle, obligatoire, duree_validite_mois, confidentiel)
SELECT 'CERTIFICAT_MEDICAL', 'Certificat médical', FALSE, 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM type_document_admin WHERE code = 'CERTIFICAT_MEDICAL');
