-- Module 1 Achats : nouveaux roles et parametres (idempotent : AchatDonneesInitiales fait les memes seeds).
-- Les tables achats (centre_cout, budget, regle_approbation, approval_step, demande_achat...) sont creees par JPA.

INSERT INTO role(code, libelle) VALUES
 ('ACHETEUR', 'Acheteur'),
 ('MAGASINIER', 'Magasinier'),
 ('PRODUCTION', 'Production'),
 ('CHEF_COMPTABLE', 'Chef comptable'),
 ('DIRECTEUR_FINANCIER', 'Directeur financier'),
 ('DIRECTION_GENERALE', 'Direction générale'),
 ('COMMERCIAL', 'Commercial'),
 ('CAISSIER', 'Caissier')
ON CONFLICT (code) DO NOTHING;

INSERT INTO parametre_systeme(code, valeur, type_valeur, description) VALUES
 ('SEUIL_N1', '100000', 'DECIMAL', 'Achats : seuil du 1er niveau d''approbation (Ar)'),
 ('SEUIL_N2', '1000000', 'DECIMAL', 'Achats : seuil du 2e niveau d''approbation (Ar)'),
 ('SEUIL_N3', '5000000', 'DECIMAL', 'Achats : seuil du 3e niveau d''approbation (Ar)'),
 ('APPROBATION_CUMULATIVE', 'true', 'TEXT', 'Achats : les niveaux d''approbation se cumulent'),
 ('JETON_EMAIL_DUREE_H', '48', 'INTEGER', 'Achats : validité des liens d''approbation par e-mail (h)'),
 ('TVA_TAUX_DEFAUT', '20', 'DECIMAL', 'Taux de TVA par défaut (%)'),
 ('DELEGATION_SI_ABSENT', 'true', 'TEXT', 'Achats : délégation au supérieur si l''approbateur est absent')
ON CONFLICT (code) DO NOTHING;
