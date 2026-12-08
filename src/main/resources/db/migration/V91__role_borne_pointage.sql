INSERT INTO role(code, libelle)
VALUES ('BORNE', 'Borne de pointage')
ON CONFLICT (code) DO NOTHING;
