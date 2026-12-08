INSERT INTO parametre_systeme(code, valeur, type_valeur, description) VALUES
    ('ALERTE_FIN_CONTRAT_JOURS_30', '30', 'INTEGER', 'Seuil d''alerte de fin de contrat à 30 jours'),
    ('ALERTE_FIN_CONTRAT_JOURS_7', '7', 'INTEGER', 'Seuil d''alerte de fin de contrat à 7 jours')
ON CONFLICT (code) DO NOTHING;
