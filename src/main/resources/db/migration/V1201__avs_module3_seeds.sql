-- Seeds pour le Module 3 AVS (Réception, reliquats, retours, réclamations)
-- Rôles AVS et paramètres système

-- 1. Nouveaux rôles AVS (Achat-Vente-Stock)
INSERT INTO role(code, libelle) VALUES
 ('ACHETEUR', 'Acheteur'),
 ('MAGASINIER', 'Magasinier'),
 ('CHEF_MAGASIN', 'Chef de magasin'),
 ('RESPONSABLE_ACHATS', 'Responsable achats'),
 ('CHEF_COMPTABLE', 'Chef comptable'),
 ('COMPTABLE', 'Comptable'),
 ('QUALITE', 'Qualité / Contrôle qualité'),
 ('FOURNISSEUR', 'Fournisseur (portail externe)')
ON CONFLICT (code) DO UPDATE SET libelle = EXCLUDED.libelle;

-- 2. Paramètres système pour Module 3 Réception
INSERT INTO parametre_systeme(code, valeur, type_valeur, description) VALUES
 -- Réception
 ('ACCEPTER_SURPLUS', 'true', 'TEXT', 'Accepter les quantités reçues supérieures aux quantités commandées (surplus)'),
 ('SURPLUS_MAX_PCT', '50', 'INTEGER', 'Pourcentage maximum de surplus autorisé par rapport à la quantité commandée'),
 ('RELANCE_RETARD_LIVRAISON_J', '2', 'INTEGER', 'Délai en jours avant relance automatique fournisseur pour retard livraison'),
 -- Mobile / PWA
 ('MOBILE_TOKEN_SECRET', 'change-me-in-production', 'TEXT', 'Clé secrète HMAC pour tokens mobiles (à changer en production)'),
 ('MOBILE_TOKEN_VALIDITY_HOURS', '48', 'INTEGER', 'Durée de validité des tokens mobiles en heures'),
 -- Réclamations
 ('RECLAMATION_DELAI_REPONSE_J', '10', 'INTEGER', 'Délai en jours pour réponse fournisseur à une réclamation'),
 ('QUALITE_SCORE_PENALITE_RECLAMATION', '5', 'INTEGER', 'Pénalité sur note qualité fournisseur par réclamation validée'),
 -- Rapprochement 3 pièces
 ('RAPPROCHEMENT_ECART_MAX_PCT', '2', 'INTEGER', 'Écart maximum % autorisé pour rapprochement automatique 3 pièces (BC/BR/Facture)')
ON CONFLICT (code) DO UPDATE SET valeur = EXCLUDED.valeur, type_valeur = EXCLUDED.type_valeur, description = EXCLUDED.description;

-- 3. Types de documents pour réception (si pas déjà existants)
INSERT INTO document_type(code, libelle, confidentiel) VALUES
 ('BON_LIVRAISON', 'Bon de livraison fournisseur', false),
 ('BON_RECEPTION', 'Bon de réception interne', false),
 ('BON_RETOUR', 'Bon de retour fournisseur', false),
 ('RECLAMATION', 'Réclamation fournisseur', true),
 ('PHOTO_RECEPTION', 'Photo de réception (état colis)', false),
 ('SIGNATURE_LIVREUR', 'Signature du livreur', false)
ON CONFLICT (code) DO UPDATE SET libelle = EXCLUDED.libelle, confidentiel = EXCLUDED.confidentiel;

-- Note: La table document_type n'existe pas dans le schéma actuel, on utilise type_document dans document
-- Les valeurs valides pour type_document sont : 'CV','CONTRAT','PIECE_IDENTITE','AUTRE'
-- Les types ci-dessus utiliseront 'AUTRE' avec entite_type pour discrimination