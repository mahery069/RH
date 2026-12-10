-- Module 2 Fournisseurs : parametres du moteur de proposition (seeds uniquement).
-- Les tables consultation, consultation_fournisseur, proforma, proforma_ligne,
-- fournisseur_article sont creees par JPA (ddl-auto=update).

INSERT INTO parametre_systeme(code, valeur, type_valeur, description) VALUES
 ('NB_FOURNISSEURS_MIN',     '3',   'INTEGER', 'Nombre minimum de fournisseurs consultés avant proposition'),
 ('SEUIL_ECART_PRIX_PCT',    '1',   'DECIMAL', 'Écart de prix (%) en dessous duquel deux offres sont équivalentes'),
 ('SEUIL_ECART_LIVRAISON_J', '0',   'INTEGER', 'Écart de livraison (jours) considéré comme équivalent'),
 ('POIDS_DEFAUT_PRIX',       '0.4', 'DECIMAL', 'Poids du prix dans le score'),
 ('POIDS_DEFAUT_LIVRAISON',  '0.3', 'DECIMAL', 'Poids du délai de livraison dans le score'),
 ('POIDS_DEFAUT_PAIEMENT',   '0.2', 'DECIMAL', 'Poids du délai de paiement dans le score'),
 ('POIDS_DEFAUT_QUALITE',    '0.1', 'DECIMAL', 'Poids de la qualité dans le score')
ON CONFLICT (code) DO NOTHING;
