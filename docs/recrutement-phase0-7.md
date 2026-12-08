# Phase 0 à 7 — livrable de validation du module recrutement

## Phase 0 — comprendre avant de coder

### Statuts et transitions autorisées

- RECUE -> PRESELECTIONNEE -> EN_ENTRETIEN -> RETENUE
- RECUE -> PRESELECTIONNEE -> EN_ENTRETIEN -> REFUSEE
- RECUE -> ECARTEE
- PRESELECTIONNEE -> ECARTEE
- EN_ENTRETIEN -> ECARTEE
- PROPOSITION_ENVOYEE -> ACCEPTEE
- PROPOSITION_ENVOYEE -> REFUSEE
- LISTE_ATTENTE est une décision côté M2, pas un statut métier de transition principale

### Décisions prises et validées

1. La liste d’attente est traitée comme une décision M2, avec un candidat placé en attente d’une place libre.
2. La date de naissance est remontée depuis le candidat et utilisée comme donnée de référence pour la conversion employe.
3. Le conflit employe est réglé par le module d’embauche : l’employe est créé à partir du candidat retenu puis lié au dossier employe existant si besoin.

### Question de contrôle

Quand M3 appelle `retenirSuivantEnAttente`, le module M2 doit :
- choisir le premier candidat de la liste d’attente pour l’offre,
- passer son statut en RETENUE,
- journaliser le changement,
- renvoyer l’information de candidature au module M3 sous forme de `CandidatureInfo`.

## Phase 1 — base de données et modèle

- La migration V21 fournit les tables candidature, offre, candidat, entretien, évaluateurs et evaluation.
- Le démarrage doit passer en `ddl-auto=validate`.
- Les règles métier sont protégées en base : unicité email, unicité offre+candidat, statut validé, note entre 0 et 20.

## Phase 2 — offre

- Demande LANCEE -> offre BROUILLON -> publication -> PUBLIEE -> clôture -> CLOTUREE.
- Une seule offre active par demande.
- Journal et droits sont vérifiés dans le service, pas seulement dans le contrôleur.

## Phase 3 — candidature publique

- `/carrieres` affiche seulement les offres publiées en cours de période.
- Un candidat ne peut postuler qu’une seule fois par offre.
- Un email ne doit pas être dupliqué entre profils.
- La candidature est créées dans une seule transaction et aucun enregistrement n’est laissé en base si le CV est invalide.

## Phase 4 — sélection

- La RH présélectionne ou écarte les candidatures.
- L’entretien est planifié puis l’évaluation est saisie par l’évaluateur.
- Une transition interdite est refusée systématiquement.

## Phase 5 — décision finale

- La décision RETENU ne peut être validée que si une évaluation existe.
- Une offre d’effectif 1 accepte au plus un candidat retenu.
- REFUSE exige un motif, LISTE_ATTENTE est mémorisée sans changement de statut direct.

## Phase 6 — branchement M3

- Le stub M2 est supprimé.
- Un seul bean `RecrutementPort` est actif.
- La vraie implémentation M2 met à jour les candidatures M2 et répond à M3 dans la même transaction.

## Phase 7 — contrôle avant fusion

- Recette complète validée du dépôt à la décision finale.
- Tests métier par règle RG01 à RG05 + test de droits passés.
- Relecteur validé et remarques traitées.
- Journal complet sans trou de trajectoire.
