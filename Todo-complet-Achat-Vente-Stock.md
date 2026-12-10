Todo complet – Projet Achat-Vente-Stock
Suite du projet Gestion RH · Équipe de 5 : Miangola, Sedra, Mahery, Larissa, Sandria
Version 1.1 – 5 décembre 2026 · Même application et même base que le SIRH : Java Spring Boot, PostgreSQL (Flyway), Python optionnel (iaservice)
Cas pratique : une entreprise de fabrication de pain et viennoiseries (« mpanao mofo ») avec des départements (Informatique, Comptabilité,
Production, Achat, Magasin, Finance, Direction générale). Elle achète des matières premières (farine, sucre, beurre, levure…) et des fournitures
(souris, clés USB…), stocke, produit et vend.
Finalité (cours) : achats, ventes, stocks et inventaires dans une seule chaîne de données fiable.

1. Principes de conception (issus du cours)
Principe

Pourquoi

Conséquence technique

Un écran CRUD ne suffit pas

Chaque transition doit respecter le métier

Table de transitions + un service par workflow qui

Toute action sensible est autorisée,

Problème actuel : Excel et emails dispersés, doublons,

Journal d'audit écrit dans la même transaction que le

horodatée et auditée

erreurs, aucune traçabilité

changement d'état ; contrôles de droits côté serveur

Relier chaque mouvement à son document

Centraliser les documents

Chaque mouvement de stock porte document_type +

refuse les transitions interdites

d'origine
Une réception validée augmente le stock

document_id + ligne_id

Éviter le double comptage

une seule fois
Le BC approuvé ne crée aucun stock

mouvement) + validation idempotente
BC = engagement, pas une entrée

physique
Conserver les prix et taux historiques

Ne jamais supprimer un document utilisé

Contrainte UNIQUE sur (ligne de réception, type

Stock « commandé » calculé à part ; seul le mouvement
RECEPTION modifie le stock physique

Une facture ancienne ne change pas si le prix ou la TVA

Prix, taux TVA et remise recopiés dans chaque ligne de

change

document

Historique complet (« tout ce qui arrive doit être entré

Suppression logique (statut ANNULE) ;

dans le système »)

versions/avenants pour les BC approuvés

1 bis. Suite du projet RH : ce qu'on réutilise (on ne refait rien)
Le module Achat-Vente-Stock est ajouté dans le même dépôt et la même base que le SIRH. Nouveaux packages mg.itu.rh.achat, .fournisseur,
.reception, .facturation, .stock, .vente à côté des packages RH. Migrations Flyway à la suite des versions RH (V1000 et plus, une plage par module)

: on ajoute des colonnes et des tables, on ne recrée jamais une table RH.
Existant RH

Réutilisation dans Achat-Vente-Stock

Ce qu'on ajoute

Socle M0 : utilisateur, role, authentification,

Mêmes comptes et même connexion ; un employé RH devient

Nouveaux rôles en seed : ACHETEUR,

droits

demandeur, approbateur, acheteur ou magasinier sans nouveau

MAGASINIER, PRODUCTION,

compte

CHEF_COMPTABLE,
DIRECTEUR_FINANCIER,
DIRECTION_GENERALE, COMMERCIAL,
CAISSIER (FINANCE, DIRECTION,
ADMIN existent déjà)

departement (arbre direction / département /

Le département du demandeur et son responsable servent

Table centre_cout liée à departement

service, id_responsable)

directement au circuit de la DA

+ budget annuel

employe,

Le chef hiérarchique du demandeur est trouvé

Rien : appel du port existant

AffectationQueryPort.idManagerDe(idEmploye),

automatiquement (1er niveau de validation), sans le ressaisir

equipeDe (module 4A)
AbsencePort.estAbsent (module 7 congés)

Si l'approbateur est en congé, la validation passe à son suppléant /

Paramètre DELEGATION_SI_ABSENT

supérieur (délégation automatique)
parametre_systeme + ParametreService

Seuils d'approbation, tolérances, TVA, options surplus, etc.

Nouvelles lignes de paramètres (seed)

journal_mouvement + JournalService

Audit de toutes les transitions (DA, BC, BR, facture, stock) dans la

Rien

même transaction
notification + NotificationService (email)

Notifications des validations, emails fournisseur, relances

Gabarits d'emails achats

document + DocumentService, PdfService

Pro-forma, BL scannés, photos, signatures, PDF des BC / BR / bons

Nouveaux types de documents

de retour / factures
Workflow RH (table de transitions, table

Même modèle de workflow ; on le généralise en approval_step

validation du module 1)

(structure du cours) pour DA, BC, factures, ajustements

JobSupervisor (tâches planifiées)

Alertes rupture, DA automatique, relances retard livraison et

regle_approbation, approval_step

Nouveaux jobs

clients, expiration des pro-forma
Jeton HMAC + QR ZXing + html5-qrcode + PWA /

Réutilisés pour les liens d'approbation par email, le QR des BC, la

APK Capacitor (WOW 2 RH, pointage)

réception mobile et l'inventaire par scan

Nouvelles pages mobiles

Assistant IA (module 8, OutilAssistant, ia-

Nouveaux outils : stock_article, da_en_attente, factures_a_payer

Classes qui implémentent

service)

; ia-service sert aussi à l'OCR des factures (M4)

OutilAssistant

Dashboard RH (lecture seule), conventions

Même règles ; le dashboard reçoit un onglet Achats / Stock /

KPI de la section 7

(audit, BigDecimal, Specification, suppression

Trésorerie

logique)
Conséquence : le module 1 ci-dessous ne crée pas de socle ; il étend celui du RH. Le gain de temps va aux effets WOW.

2. Cartographie des flux
Flux

Chaîne

Module

Achats

DA (expression de besoin) → validation hiérarchique → service achat (stock dispo ? → dispatch) →

M1 → M2 → M3 → M4

consultation ≥ 3 fournisseurs (pro-forma) → proposition du système → Finance → Direction générale →
BC → réception (BL / BR) → facture → paiement
Ventes

Devis → commande → réservation → livraison → facture → encaissement

M5 → M4

Stocks

Réception, sortie, transfert, retour, rebut, ajustement (+ quarantaine)

M5 (M3 pour la réception)

Inventaire

Comptage → rapprochement → approbation → mouvement correctif

M5

Chemin logique d'une DA : Demandeur (ex. Informatique) → Chef hiérarchique du demandeur → Service achat → Service finance → Direction
générale (médiateur final).
Matière première : seuls le service achat et la production peuvent demander. Si la production demande, l'achat consulte le magasinier :
disponible = fin de demande et dispatch ; sinon consultation fournisseurs.
Non matière première : l'achat consulte d'abord le stock magasin ; si disponible, la DA s'arrête et le stock est dispatché au demandeur.

3. Répartition de l'équipe
Module

Périmètre

Responsable

Charge

M1

Extension du socle RH (nouveaux rôles, centres de coût, budgets, approbation générique) + Demande d'achat

Miangola

Moyenne, puis

+ workflow d'approbation + tableau de bord final
M2

Fournisseurs, consultation (≥ 3 pro-forma), moteur de proposition, arbitrage Finance / DG, bon de commande

dashboard
Sedra

Forte

Mahery

Moyenne à forte

Larissa

Forte

Sandria

Forte

et avenants
M3

Réception (BL / BR), reliquats (RAL), surplus, bons de retour, quarantaine à la réception, réclamations
fournisseur

M4

Factures fournisseur et client (HT, TVA, TTC), rapprochement 3 pièces, blocages, paiements partiels, avoirs,
encaissements, trésorerie

M5

Articles, dépôts, mouvements de stock, valorisation, quarantaine, dispatch interne, inventaire, ventes (devis →
livraison)

Interfaces entre modules (à figer en premier, chacun simule les autres avec des stubs)
De

Vers

Interface

Déclencheur

M5

M1, M2

StockQueryPort.disponible(idArticle, idDepot), quantiteQuarantaine(idArticle)

Contrôle de disponibilité
d'une DA

M1

M5

DispatchService.dispatcher(idDA, lignes) (sortie de stock vers le demandeur)

Article disponible en stock

M1

M2

DA au statut APPROUVEE (lignes à acheter)

Validation hiérarchique
terminée, stock insuffisant

M5

M1

DemandeAchatService.creerAutomatique(article, qte)

Stock sous le seuil
minimum (matière
première)

M2

M3, M4

BC au statut APPROUVE / ENVOYE avec lignes, prix, délais, conditions de paiement

Confirmation de la DG

M3

M5

MouvementStockService.entrer(RECEPTION | QUARANTAINE, ligneBR), sortir(RETOUR_FOURNISSEUR,

Validation du BR / du bon

ligneRetour)

de retour

M3

M4

ReceptionQueryPort.quantiteAcceptee(ligneBC), quantiteRetournee, reliquat

Rapprochement 3 pièces

M5

M4

Livraison client validée (lignes livrées)

Création de la facture client

Tous

Socle

Existants RH : JournalService, NotificationService, DocumentService, PdfService, ParametreService,

Chaque changement d'état

RH +

JobSupervisor, AffectationQueryPort, AbsencePort. Nouveaux (M1) : NumerotationService,

M1

ApprobationService, BudgetPort

Conventions communes
Packages mg.itu.rh.<module> (même projet que le SIRH) avec modeles, repository, service, controller, dto. Migrations Flyway à la suite du RH :
V1000–1099 = M1, V1100 = M2, V1200 = M3, V1300 = M4, V1400 = M5.

Tables en snake_case au singulier ; champs d'audit created_at, created_by, updated_at, updated_by. Statuts et types : table de référence + enum
Java + seed.
Montants et quantités : BigDecimal / NUMERIC(14,2) (quantités NUMERIC(14,3) pour les kg de farine). Devise : Ariary (Ar).
Toute liste : filtres multicritères (Specification) + pagination. Chaque règle bloquante renvoie un message clair.
Numérotation unique et jamais réutilisée : DA-2026-0001, PF-, BC-, BL-, BR-, RET-, REC-, FF-, FC-, AV-, PAY-, DEV-, CMD-, INV-.
Git : une branche par module, fusion par pull request.

MODULE 1 : Extension du socle RH + Demande d'achat et workflow d'approbation
Responsable : Miangola · Livré en premier (ApprobationService et BudgetPort) pour que personne ne soit bloqué
Je fournis : NumerotationService, ApprobationService générique (réutilisé par M2, M4, M5), BudgetPort (budget disponible par centre de coût), seeds
des nouveaux rôles et paramètres, DA approuvées pour M2.
J'utilise (déjà dans le RH) : utilisateur, role, departement, employe, AffectationQueryPort.idManagerDe, AbsencePort, JournalService,
NotificationService, DocumentService, ParametreService, JobSupervisor. Et : StockQueryPort, DispatchService (M5, stubs au début).

1. Tables
Ne pas recréer (tables RH existantes) : utilisateur, role, departement, employe, affectation, parametre_systeme, journal_mouvement, notification,
document.

Seeds à ajouter dans role : ACHETEUR, MAGASINIER, PRODUCTION, CHEF_COMPTABLE, DIRECTEUR_FINANCIER, DIRECTION_GENERALE,
COMMERCIAL, CAISSIER ; tout employé actif peut être DEMANDEUR ; le chef hiérarchique vient de idManagerDe ou de departement.id_responsable.
Seeds de paramètres achats dans parametre_systeme.
centre_cout (id, code, libelle, id_departement → table RH) ; budget (id, id_centre_cout, annee, montant_alloue) — engagé et consommé calculés
depuis BC et factures.
compteur_numerotation (prefixe, annee, dernier_numero) pour NumerotationService.
regle_approbation (id, type_document DA/BC/FACTURE, niveau, montant_min, montant_max, role_requis, cumulatif) — seuils configurables.
approval_step (id, document_type, document_id, level, role_requis, approver_id, decision EN_ATTENTE/APPROUVE/REJETE/RENVOYE, commentaire,
decided_at) — exactement la structure du cours.
demande_achat (id, reference, id_demandeur → utilisateur RH, id_departement, id_centre_cout, nature
MATIERE_PREMIERE/NON_MATIERE_PREMIERE, urgence NORMALE/URGENTE, justification, date_souhaitee, montant_estime, statut) ;
demande_achat_ligne (id, id_da, id_article, description_libre, quantite, prix_estime, qte_dispatchee, qte_a_acheter, statut_ligne).
Statuts DA : BROUILLON → SOUMISE → APPROUVEE ou REJETEE → (SERVIE_PAR_STOCK | EN_CONSULTATION) → COMMANDEE → CLOTUREE ; ANNULEE
possible avant commande.

2. Fonctionnalités et pages
MVP

Ajout des droits des nouveaux rôles dans la configuration Spring Security existante, entrées de menu Achats / Stock / Finance

MVP

Centres de coût (rattachés aux départements RH), budgets annuels — /admin/centres-cout, /admin/budgets

MVP

Paramètres (seuils, tolérances, TVA, délais) — /admin/parametres ; règles d'approbation — /admin/regles-approbation

MVP

DA : saisie du besoin, quantité, date souhaitée, centre de coût, justification — /da, /da/nouvelle, /da/{id}

MVP

Workflow : niveau calculé selon le montant (ex. ≤ 100 000 Ar → chef comptable ; au-delà → directeur financier / directeur de service ; N1 ≤ 1

M, N2 ≤ 5 M, N3 au-delà) — /validations (mes validations en attente)
MVP

Contrôle de disponibilité par l'acheteur : appel à StockQueryPort ; si disponible → dispatch (M5) et DA SERVIE_PAR_STOCK ; dispatch partiel

possible (ligne : 6 en stock, 4 à acheter)
MVP

Branchement sur le journal, les notifications et les documents RH existants (pages /journal et /notifications déjà faites)

Should

Délégation automatique : approbateur absent (AbsencePort) → validation transmise à son supérieur, tracée dans le journal

Should

Frise chronologique de la DA (qui a validé quoi, quand, avec quel motif)

Should

Tableau de bord global (fin de projet, voir section 7)

WOW 1 : validation en un clic par email + suivi en direct
Démo : le demandeur soumet une DA de 450 000 Ar ; le chef de département reçoit un email HTML avec le résumé et deux boutons « Approuver
» / « Rejeter ». Il clique depuis son téléphone : la frise de la DA se met à jour en direct sur l'écran du demandeur (badge qui passe au vert, sans
recharger la page).
Technique : Spring Mail (Mailpit ou Gmail SMTP en démo) + template Thymeleaf ; lien /approbation/email?t=<jeton> signé HMAC-SHA256 (id
step, décision, expiration 48 h, usage unique) ; un rejet ouvre une petite page qui exige le motif. Mise à jour en direct par Server-Sent Events
(/da/{id}/flux) ou WebSocket STOMP.
Contrôles : jeton expiré ou déjà utilisé refusé ; le serveur revérifie le rôle et que l'approbateur n'est pas le créateur.

WOW 1 bis (Could) : jauge budgétaire en direct
Pendant la saisie de la DA, une jauge affiche le budget du centre de coût : alloué / engagé / consommé / reste, et ce qu'il restera après la
demande (rouge si dépassement). Calcul en AJAX à chaque changement de quantité ou de prix (Chart.js).

3. Règles métier
Le créateur d'un document ne peut jamais l'approuver (contrôle côté serveur, pas seulement l'écran).
Seuils et caractère cumulatif des validations lus dans regle_approbation, jamais en dur. Exemple : seuil chef comptable = 100 000 Ar (paramètre).
Pour soumettre : au moins une ligne, quantité > 0, centre de coût, justification, date souhaitée non passée.
Une DA de matière première ne peut être créée que par ACHETEUR ou PRODUCTION.

Un rejet exige un motif et termine la DA ; un renvoi la remet en BROUILLON ; une DA approuvée n'est plus modifiable.
Chaque transition écrit le journal et notifie le prochain acteur dans la même transaction.
Paramètres : SEUIL_N1 (100 000), SEUIL_N2 (1 000 000), SEUIL_N3 (5 000 000), APPROBATION_CUMULATIVE (true), JETON_EMAIL_DUREE_H (48),
TVA_TAUX_DEFAUT (20).

4. Ordre de travail et tests
±0 Migration V1000 : nouveaux rôles, centres de coût, budgets, paramètres ; seeds (employés RH existants rattachés aux départements de la
boulangerie)
±0 NumerotationService et BudgetPort (à livrer semaine 1) ; vérifier que JournalService, NotificationService (email), DocumentService du RH couvrent
les besoins
±0 ApprobationService générique + regle_approbation
±0 DA + workflow + mes validations + dispatch par stock (stub M5)
±0 WOW 1 (email + SSE), puis jauge budgétaire
Tests : approbation par le créateur refusée ; chef hiérarchique trouvé via idManagerDe ; approbateur en congé → délégation ; DA de 50 000 Ar → 1 niveau, de 2 M → 3
niveaux (cumulatif) ; rejet sans motif refusé ; jeton email rejoué refusé ; DA matière première par un DEMANDEUR Informatique refusée ; stock suffisant → DA
SERVIE_PAR_STOCK sans consultation.

MODULE 2 : Fournisseurs, consultation, proposition et bon de commande
Responsable : Sedra
Je fournis : BonCommandeQueryPort (lignes, prix convenus, quantités, conditions de paiement, date de livraison prévue) pour M3 et M4 ; BC envoyés.
J'utilise : DA approuvées (M1), ApprobationService, BudgetPort, NotificationService, DocumentService, JournalService.

1. Tables
fournisseur (id, code, raison_sociale, nif, stat, email, telephone, adresse, delai_paiement_defaut_j, note_qualite, actif) ; fournisseur_article
(id_fournisseur, id_article, dernier_prix, delai_livraison_moyen_j).
consultation (id, reference, id_da, date_lancement, date_limite_reponse, statut OUVERTE/CLOTUREE/ATTRIBUEE/ANNULEE) ;
consultation_fournisseur (id_consultation, id_fournisseur, date_envoi, a_repondu).
proforma (id, reference_fournisseur, id_consultation, id_fournisseur, date_offre, validite_jusqu_au, delai_livraison_j, date_livraison_prevue,
delai_paiement_j, conditions, montant_ht, statut RECUE/RETENUE/ECARTEE) ; proforma_ligne (id, id_proforma, id_da_ligne, id_article, quantite,
prix_unitaire, taux_tva, qualite_note).
critere_priorite (id, id_consultation, critere PRIX/DELAI_LIVRAISON/DELAI_PAIEMENT/QUALITE/CAPACITE_RECEPTION, poids, defini_par
DEMANDEUR/FINANCE/ACHAT/DG).
proposition_choix (id, id_consultation, id_proforma_propose, score, avantages, inconvenients, ecart_prix_pct, ecart_delai_livraison_j,
ecart_delai_paiement_j, avis_finance, decision_dg, motif_dg, urgence_dg).
bon_commande (id, numero, version, id_bc_origine nullable, id_fournisseur, id_proforma, date_commande, date_livraison_prevue,
delai_paiement_j, conditions, montant_ht, montant_tva, montant_ttc, statut) ; bon_commande_ligne (id, id_bc, id_da_ligne (origine conservée),
id_article, quantite, prix_unitaire, taux_tva, qte_recue, qte_facturee).
Statuts BC : BROUILLON → SOUMIS → APPROUVE → ENVOYE → PARTIELLEMENT_RECU → RECU → CLOTURE ; ANNULE ; une modification après
approbation crée une version / avenant (version+1) qui repasse en validation si nécessaire.

2. Fonctionnalités et pages
MVP

Fiches fournisseurs — /fournisseurs

MVP

Consultation depuis une DA approuvée : choisir au moins 3 fournisseurs — /consultations/{id}

MVP

Saisie des pro-forma (offre / devis = future facture) avec pièce jointe — /consultations/{id}/proformas

MVP

Moteur de proposition : classe les offres, propose la moins chère avec les règles de départage, affiche avantages / inconvénients et les écarts

(prix, délai de livraison, délai de paiement, KPI par rapport au prix moyen)
MVP Circuit de décision : Achat → Finance (budget, marge, paiement) → Direction générale (médiateur final, peut forcer « urgent » ou « pas
maintenant »)
MVP

Génération du BC depuis les lignes de DA approuvées (fusion possible de plusieurs DA pour un même fournisseur) ; contenu : fournisseur,

prix convenu, délai, taxes, quantités, conditions
Should

Avenants / versions de BC avec comparaison v1 / v2

Should

Historique des prix par article et par fournisseur

Règles du moteur de proposition (à coder et tester)
1. Écart de prix > SEUIL_ECART_PRIX (ex. 1 %) → le moins cher est proposé.
2. Même prix (écart ≤ seuil) → celui qui livre le plus tôt.
3. Même prix et même date de livraison → celui qui se paie le plus tard (60 j plutôt que comptant).
4. Cas mixte (ex. 1 % moins cher mais livre demain et paie tout de suite vs plus cher, livre dans 1 semaine, paie à 60 j) → score pondéré selon les
priorités : date d'arrivée et disponibilité définies par le demandeur, marge et paiement par la finance, capacité de réception par le service
achat. La DG tranche.
Exemple du cours : 100 unités à 10 000 Ar ou 9 500 Ar avec délai plus long → le système montre l'économie (50 000 Ar, −5 %) et le délai supplémentaire.

WOW 2 : comparateur intelligent des offres + simulateur de priorités
Démo : 3 offres côte à côte, la meilleure surlignée avec le badge « Recommandé ». Un graphique radar (prix, délai de livraison, délai de
paiement, qualité) superpose les fournisseurs. La DG déplace des curseurs de poids (« urgence ») : le classement se recalcule en direct et la
recommandation peut changer sous ses yeux.
Technique : service MoteurPropositionService (règles 1 à 3 puis score normalisé min-max) exposé en JSON /api/consultations/{id}/classement?
poidsPrix=.. ; front Chart.js (radar + barres d'écart). Phrase générée par gabarit : « Fournisseur B est 5 % moins cher (−50 000 Ar) mais livre 6
jours plus tard ».

WOW 2 bis : portail fournisseur + BC PDF envoyé par email
Chaque fournisseur consulté reçoit un email avec un lien sécurisé (jeton, expiration) vers une page publique où il saisit lui-même ses prix, délais
et joint son pro-forma : plus de ressaisie par l'acheteur.
À l'approbation, le BC est généré en PDF (OpenPDF / Flying Saucer) avec un QR code (numéro + version) et envoyé automatiquement au
fournisseur par email ; le QR sera scanné à la réception (M3).

3. Règles métier
Minimum 3 fournisseurs consultés (paramètre) avant de pouvoir proposer ; une exception (fournisseur unique) exige un motif validé par la Finance.
Un pro-forma expiré ne peut pas être retenu. Le pro-forma retenu devient la référence de la future facture (lien conservé BC → pro-forma →
facture).
Le dossier envoyé à la direction financière contient prix, délai de livraison et délai de paiement de chaque offre.

La Finance confirme la disponibilité budgétaire avant engagement ; si budget insuffisant mais DG = URGENT → validé avec trace « forcé par DG ».
Si la DG dit « pas maintenant », la consultation est mise en attente même si le demandeur dit urgent.
Le BC approuvé ne crée aucun stock ; il alimente seulement le « stock commandé » et le budget engagé.
Chaque ligne de BC garde le lien vers sa ligne de DA d'origine.
Après approbation : toute modification = nouvelle version, l'ancienne est conservée en lecture seule.
Paramètres : NB_FOURNISSEURS_MIN (3), SEUIL_ECART_PRIX_PCT (1), SEUIL_ECART_LIVRAISON_J (0),
POIDS_DEFAUT_PRIX/LIVRAISON/PAIEMENT/QUALITE.

4. Ordre de travail et tests
±0 Fournisseurs, seeds (3 minoteries, 3 fournisseurs informatiques)
±0 Consultation et saisie des pro-forma
±0 Moteur de proposition (tests unitaires d'abord sur les 4 règles)
±0 Circuit Finance / DG, génération BC, BonCommandeQueryPort pour M3 et M4
±0 WOW 2 (radar + curseurs), puis portail fournisseur et PDF/email
Tests : moins de 3 fournisseurs → proposition refusée ; égalité de prix → départage par livraison puis paiement ; écart de 1 % avec priorités → score ; BC approuvé →
stock physique inchangé ; modification d'un BC approuvé → version 2 ; DG URGENT malgré budget insuffisant → trace.

MODULE 3 : Réception, reliquats, retours et réclamations
Responsable : Mahery
Je fournis : ReceptionQueryPort (quantiteAcceptee, quantiteRetournee, reliquat, surplus par ligne de BC) pour M4.
J'utilise : BonCommandeQueryPort (M2), MouvementStockService (M5), DocumentService, NotificationService (email fournisseur), JournalService,
ParametreService.

1. Tables
bon_livraison (id, numero_bl_fournisseur, id_bc, id_fournisseur, date_livraison, livreur_nom, signature_livreur (document), statut) ;
bon_livraison_ligne (id, id_bl, id_bc_ligne, qte_livree).
bon_reception (id, numero, id_bl, id_bc, id_depot, date_reception, id_receptionnaire, statut BROUILLON/VALIDE/ANNULE) ; bon_reception_ligne
(id, id_br, id_bc_ligne, qte_livree, qte_acceptee, qte_refusee, qte_quarantaine, qte_surplus, motif_ecart, lot, date_peremption).
bon_retour (id, numero, id_br, id_fournisseur, date, motif, statut, avoir_attendu) ; bon_retour_ligne (id, id_bon_retour, id_bc_ligne, quantite, motif
MAUVAIS_ETAT/NON_CONFORME/SURPLUS/AUTRE).
reclamation (id, numero, id_bc, id_bc_ligne, type DETERIORATION/MAUVAISE_QUALITE/AUTRE, description, quantite_concernee, date, statut
OUVERTE/ENVOYEE/REPONDUE/CLOTUREE, reponse_fournisseur) + photos (document).
Reliquat (RAL) par ligne de BC = quantité commandée − quantité acceptée cumulée : calculé, jamais stocké.

2. Fonctionnalités et pages
MVP

Saisie du BL fournisseur à l'arrivée, puis BR ligne par ligne (BR = BL en qualité et en quantité si tout est conforme) — /receptions,

/receptions/nouvelle?bc=
MVP

Validation du BR → appel M5 : entrée en stock des quantités acceptées (une seule fois), entrée en quarantaine des non-conformes utilisables

Livraison partielle (ex. 10 commandés, 5 livrés) : RAL affiché, BC passe PARTIELLEMENT_RECU ; le blocage est posé dès la réception : seule
la partie reçue sera payable (M4), jamais les 10
MVP

MVP

Bon de retour : produits non recevables rendus au livreur (« nous attestons avoir reçu mais remis au livreur vu leur état »), ex. 10

commandés, 8 recevables → retour de 2 ; sortie de stock tracée si déjà entrés
MVP

Surplus : option paramétrable ACCEPTER_SURPLUS ; si accepté, surplus enregistré à part (payé plus tard / renégocié) ; sinon bon de retour

automatique sur le surplus
MVP Réclamation après usage (ex. 10 reçus et payés, 2 défectueux) : depuis la fiche BC, clic sur la ligne → pop-up pré-rempli (BC, ligne, article,
fournisseur), choix du type, description → envoi par email au fournisseur — /reclamations
Should

Vue « rapprochement BC / BL / BR » par commande avec anomalies en rouge

Should

Alerte de retard de livraison (date prévue dépassée et RAL > 0), relance email au fournisseur

WOW 3 : réception mobile par scan du QR du BC + photos + signature du livreur
Démo : le magasinier scanne avec son téléphone le QR imprimé sur le BC (WOW 2 bis) : l'écran de réception s'ouvre pré-rempli avec les lignes
et quantités attendues. Il saisit les quantités avec des gros boutons +/−, prend en photo les sacs de farine abîmés, fait signer le livreur au doigt
sur l'écran. En validant : BR et bon de retour PDF générés, stock mis à jour en direct sur le tableau du magasin.
Technique : page responsive / PWA ; lecture QR avec html5-qrcode ; photo via <input type="file" accept="image/*" capture="environment">
stockée par DocumentService ; signature sur <canvas> (signature_pad.js) envoyée en PNG ; PDF du BR et du bon de retour.

WOW 3 bis : réclamation fournisseur automatique par email avec photos
La réclamation part en email HTML au fournisseur avec les photos en pièces jointes et un lien de réponse sécurisé ; la réponse du fournisseur
(accepte avoir / remplacement / refuse) revient dans le système et notifie l'acheteur et la finance. Compteur de réclamations par fournisseur qui
baisse sa note qualité (utilisée par le moteur M2).

3. Règles métier
Une réception ne se fait que sur un BC ENVOYE ou PARTIELLEMENT_RECU ; quantité acceptée cumulée ≤ commandée + surplus autorisé.
Une réception validée augmente le stock une seule fois (double validation refusée).
qte_livree = qte_acceptee + qte_refusee + qte_quarantaine (+ qte_surplus) ; tout écart exige un motif.
Tout refus génère un bon de retour ; un retour fournisseur = sortie de stock tracée + avoir attendu (M4).
Exemple : 10 commandés, 20 livrés dont 5 défectueux → 5 défectueux retournés, 15 acceptés (10 au prix convenu, 5 en surplus si l'option
l'autorise, paiement du surplus différé).
Une réclamation n'est possible que sur une ligne de BC déjà reçue ; quantité réclamée ≤ quantité acceptée.
Tout ce qui arrive est enregistré, même hors commande (réception « non attendue » en quarantaine).
Paramètres : ACCEPTER_SURPLUS (true), SURPLUS_MAX_PCT (50), RELANCE_RETARD_LIVRAISON_J (2).

4. Ordre de travail et tests
±0 Tables V300 + seeds, ReceptionQueryPort (M4 l'attend)
±0 BL / BR + appel M5 (stub au début), RAL calculé
±0 Bon de retour, surplus, quarantaine à la réception
±0 Réclamations (pop-up + email)
±0 WOW 3 (mobile, QR, photo, signature) puis WOW 3 bis

Tests : double validation d'un BR → stock inchangé la 2e fois ; 10 commandés / 5 livrés → RAL 5 ; 10 livrés / 8 recevables → bon de retour de 2 ; surplus refusé si option
désactivée ; réclamation de 3 sur 2 acceptés refusée.

MODULE 4 : Factures, rapprochement 3 pièces, paiements et encaissements
Responsable : Larissa
Je fournis : FactureQueryPort (statut et reste à payer), données de trésorerie pour le tableau de bord, budget consommé pour BudgetPort.
J'utilise : BonCommandeQueryPort (M2), ReceptionQueryPort (M3), livraisons client (M5), ApprobationService, NotificationService, DocumentService,
JournalService, ParametreService.

1. Tables
facture_fournisseur (id, numero_interne, numero_fournisseur, id_fournisseur, id_bc, date_facture, date_echeance, montant_ht, montant_tva,
montant_ttc, statut_validation, statut_reglement, motif_blocage) avec UNIQUE(id_fournisseur, numero_fournisseur) contre les doublons ;
facture_fournisseur_ligne (id, id_facture, id_bc_ligne, quantite, prix_unitaire, taux_tva, montant_ht, resultat_match
OK/ECART_PRIX/ECART_QTE/NON_RECU).
exception_rapprochement (id, id_facture, id_ligne, type, motif, id_autorise_par, date) — exception motivée de la Finance.
paiement (id, numero, sens DECAISSEMENT/ENCAISSEMENT, id_tiers, date, montant, mode ESPECES/CHEQUE/VIREMENT/MOBILE_MONEY,
reference) ; paiement_affectation (id_paiement, id_facture, montant) — un paiement partiel peut être réparti sur plusieurs factures.
avoir_fournisseur (id, numero, id_fournisseur, id_bon_retour nullable, id_reclamation nullable, montant_ht, tva, ttc, statut) ; avoir_client.
facture_client (id, numero, id_client, id_livraison, date, echeance, ht, tva, ttc, statut) ; facture_client_ligne.
Statuts : validation (SAISIE → RAPPROCHEE / BLOQUEE → VALIDEE) et règlement (A_PAYER → PARTIELLEMENT_PAYEE → SOLDEE) sont distincts,
comme demandé dans le cours.

2. Fonctionnalités et pages
MVP

Saisie de la facture fournisseur liée au BC et au pro-forma retenu (le pro-forma « devient » la facture), comparée à lui ; calcul HT, TVA, TTC ;

taux et prix historiques conservés — /factures-fournisseur
MVP

Rapprochement 3 pièces ligne par ligne : BC (prix, quantité) × réception acceptée (M3) × facture ; suivi des quantités déjà facturées

MVP

Tolérances (écart prix / quantité) ; hors seuil = facture bloquée ; la Finance résout le litige ou autorise une exception motivée

MVP

Échéancier : date d'échéance = date facture (ou réception) + délai de paiement du BC ; liste des factures à payer cette semaine —

/echeancier
MVP

Paiements partiels et affectations — /paiements

MVP

Avoirs fournisseur suite à retour ou réclamation, imputés sur les factures suivantes

MVP

Facture client depuis une livraison (M5), encaissements partiels — /factures-client, /encaissements

Should

Balance âgée fournisseurs / clients, relances clients

Cas du cours à implémenter tels quels
55 acceptées, facture de 60 → les 5 excédentaires sont bloquées selon la règle retenue ; 55 × 10 000 = 550 000 Ar HT, TVA 20 % = 110 000 Ar,
TTC 660 000 Ar.
Commande de souris et de clés USB : clés USB reçues mais seule la facture des souris est arrivée → la facture des souris n'est pas payée tant que
les souris ne sont pas reçues ; on attend la facture des clés USB pour les payer.
Toute facture présente sans ses produits n'est pas payée ; tout produit reçu doit être facturé avant paiement.
10 commandés, 15 reçus (surplus accepté) → les 10 sont payés selon le délai convenu, les 5 du surplus sont mis en paiement différé.

WOW 4 : écran de rapprochement 3 pièces « feux tricolores »
Démo : pour une facture, trois colonnes côte à côte (BC | Réception | Facture), une ligne par article avec un feu vert / orange (écart dans la
tolérance) / rouge (bloquée). Un bouton « Autoriser une exception » ouvre une fenêtre qui exige un motif ; le feu passe au bleu « exception
autorisée par X ». Le bouton Payer reste grisé tant qu'un feu est rouge.
Technique : RapprochementService.comparer(idFacture) retourne une liste de lignes avec écarts calculés ; front simple (Thymeleaf + CSS) ;
recalcul automatique quand une réception arrive (événement Spring ReceptionValideeEvent).

WOW 4 bis : lecture automatique de la facture PDF (OCR) + prévision de trésorerie
Glisser-déposer la facture PDF / photo : un petit service Python (FastAPI + Tesseract / pdfplumber, ou une IA si disponible) extrait numéro, date,
fournisseur, totaux et propose le pré-remplissage ; l'utilisateur confirme. Repli sans IA : saisie manuelle, le flux n'est jamais bloqué.
Calendrier de trésorerie sur 60 jours : décaissements prévus (échéances fournisseurs) et encaissements prévus (factures clients), courbe du
solde prévisionnel (Chart.js), jours en rouge si solde négatif.
Relance automatique par email des clients en retard (tâche planifiée @Scheduled).

3. Règles métier
Une même facture fournisseur (fournisseur + numéro) ne peut pas être saisie deux fois.
Quantité facturée cumulée ≤ quantité acceptée (+ surplus accepté) ; sinon blocage de l'excédent.
Écart de prix > TOLERANCE_PRIX_PCT ou de quantité > TOLERANCE_QTE_PCT → BLOQUEE ; seule la Finance lève le blocage avec un motif
(journalisé).
Paiement impossible sur une facture non VALIDEE ; somme des affectations ≤ montant du paiement et ≤ reste à payer de chaque facture.
Une facture SOLDEE n'est plus modifiable ; une correction passe par un avoir.
La validation (approbation) et le règlement (paiement) sont faits par deux personnes différentes.
Paramètres : TOLERANCE_PRIX_PCT (2), TOLERANCE_QTE_PCT (0), TVA_TAUX_DEFAUT (20, illustratif), RELANCE_CLIENT_J (7, 15, 30),
HORIZON_TRESORERIE_J (60).

4. Ordre de travail et tests
±0 Tables V400, calcul HT / TVA / TTC (tests unitaires)
±0 Facture fournisseur + anti-doublon + rapprochement (stubs M2 / M3)
±0 Blocage, exception, échéancier, paiements partiels, avoirs
±0 Facture client et encaissements (avec M5)
±0 WOW 4 (feux), puis trésorerie, relances, OCR en dernier
Tests : facture en double refusée ; 55 acceptées / 60 facturées → 5 bloquées ; facture sans réception → non payable ; paiement partiel 300 000 sur 660 000 →
PARTIELLEMENT_PAYEE ; un paiement réparti sur 2 factures ; exception sans motif refusée.

MODULE 5 : Stocks, quarantaine, inventaire et ventes
Responsable : Sandria
Je fournis : StockQueryPort (disponible, réservé, commandé, quarantaine), MouvementStockService (entrer, sortir, transférer), DispatchService, livraisons
client validées pour M4.
J'utilise : DemandeAchatService.creerAutomatique (M1), BonCommandeQueryPort (stock commandé), ApprobationService, JournalService,
NotificationService, ParametreService.

1. Tables
article (id, code, code_barre, libelle, categorie, type MATIERE_PREMIERE/FOURNITURE/PRODUIT_FINI, unite, stock_min, stock_max, prix_vente,
taux_tva, actif) ; depot (id, code, libelle, type MAGASIN/PRODUCTION/QUARANTAINE) ; emplacement (optionnel).
mouvement_stock (id, date, id_article, id_depot, sens ENTREE/SORTIE, type
RECEPTION/SORTIE_SERVICE/TRANSFERT/RETOUR_FOURNISSEUR/RETOUR_CLIENT/REBUT/AJUSTEMENT/QUARANTAINE/LIBERATION_QUARANTAINE/LIVR
quantite, cout_unitaire, document_type, document_id, ligne_id, lot, id_utilisateur) — jamais modifié ; une erreur se corrige par un mouvement
inverse.
stock_valorisation (id_article, cump, date_maj) — CUMP recalculé à chaque entrée.
quarantaine (id, id_article, quantite, motif, origine, statut EN_QUARANTAINE/LIBEREE/REBUTEE, id_decideur, motif_decision).
inventaire (id, numero, date, id_depot, type TOTAL/TOURNANT, statut OUVERT/COMPTE/RAPPROCHE/APPROUVE/CLOTURE) ; inventaire_ligne
(id_article, qte_theorique (figée à l'ouverture), qte_comptee, ecart, valeur_ecart, motif).
client ; devis + lignes ; commande_client + lignes ; reservation_stock (id_commande_ligne, id_article, quantite, statut) ; livraison_client +
lignes.
Le stock disponible = somme des mouvements − réservations − quarantaine : calculé (vue SQL ou table de cumul mise à jour dans la même transaction).

2. Fonctionnalités et pages
MVP

Articles, dépôts, fiche stock par article (physique, réservé, commandé, quarantaine, disponible, CUMP) — /articles, /stock

MVP

Mouvements : réception (via M3), sortie vers un service / dispatch d'une DA, transfert entre dépôts, retour, rebut, ajustement motivé —

/stock/mouvements
MVP

Quarantaine (« 40aine ») : produits peu conformes (ex. sucre roux livré au lieu du sucre blanc) mis de côté ; sortie possible en cas d'urgence

avec motif et approbation — /stock/quarantaine
MVP

Inventaire : ouverture (quantités théoriques figées) → comptage → rapprochement → approbation → mouvements correctifs — /inventaires

MVP

Ventes : devis → commande → réservation du stock → livraison (sortie) → facture (M4) → encaissement — /devis, /commandes, /livraisons

Should

Seuil minimum → DA automatique de matière première vers M1

Should

Gestion des lots et dates de péremption (FEFO pour la farine, le beurre)

WOW 5 : inventaire mobile par scan de code-barres
Démo : deux personnes comptent en même temps avec leur téléphone : scan du code-barres ou du QR de l'étiquette d'emplacement, saisie de
la quantité. Sur le PC du responsable, un tableau se remplit en direct, les écarts s'affichent en couleur et en valeur (Ar) ; un clic « Approuver »
génère les mouvements correctifs.
Technique : PWA + html5-qrcode (codes EAN et QR) ; génération des étiquettes QR des articles et emplacements en PDF (ZXing) ; mise à jour en
direct par SSE ; quantités théoriques figées à l'ouverture pour ne pas fausser l'écart.

WOW 5 bis : alerte de rupture + réapprovisionnement automatique
Tâche planifiée qui calcule la consommation moyenne des 30 derniers jours et le nombre de jours de stock restant (« Farine T55 : 4 jours restants
») ; sous le seuil, une DA de matière première est créée automatiquement au nom du service achat et une notification + email partent.
Graphique d'évolution du stock par article (Chart.js).

3. Règles métier
Pas de stock négatif (sortie refusée si disponible insuffisant) sauf paramètre contraire.
Chaque mouvement est relié à son document d'origine ; aucun mouvement sans document.
Seul le mouvement RECEPTION (M3) fait entrer les achats ; le BC n'y touche pas.
Stock en quarantaine non disponible ; sa libération exige un motif et un approbateur différent du demandeur.
Un ajustement ou un rebut au-delà d'une valeur seuil passe par l'approbation (ApprobationService).
Pendant un inventaire ouvert sur un dépôt, les mouvements sur ce dépôt sont bloqués ou signalés.
Une réservation bloque la quantité pour une commande client ; une livraison ne dépasse pas la quantité commandée.
Paramètres : STOCK_NEGATIF_AUTORISE (false), SEUIL_APPROBATION_AJUSTEMENT (200 000 Ar), DA_AUTO_ACTIVE (true),
JOURS_CONSOMMATION_MOYENNE (30).

4. Ordre de travail et tests
±0 Tables V500, seeds (farine, sucre blanc, sucre roux, beurre, levure, souris, clés USB, pains, croissants)
±0 StockQueryPort et MouvementStockService (M1 et M3 les attendent en priorité)
±0 Dispatch, transferts, quarantaine, CUMP
±0 Inventaire, ventes (devis → livraison)
±0 WOW 5 (scan), puis alertes et DA automatique

Tests : sortie supérieure au disponible refusée ; mouvement sans document refusé ; quarantaine non visible dans le disponible ; inventaire avec écart → mouvement
correctif après approbation ; réservation qui réduit le disponible ; CUMP correct après 2 entrées à prix différents.

6. Couverture du sujet (contrôle : rien n'est oublié)
Exigence du sujet (.txt et diapositives)

Module

Expression de besoin par l'utilisateur du service (département, direction)

M1

Validation par le supérieur hiérarchique selon le montant (seuil paramétrable 100 k, N1/N2/N3 ;

M1

cumulatif configurable)
Créateur différent de l'approbateur, contrôle côté serveur ; approval_step

M1

Non matière première : consultation du stock magasinier, dispatch si disponible

M1 + M5

Matière première : demande seulement par achat ou production ; stock en temps réel

M1 + M5

Consultation d'au moins 3 fournisseurs, saisie des pro-forma (devis → future facture)

M2

Le système propose le moins cher et le choix (seuils de prix, livraison, paiement ; départage)

M2

Priorités : demandeur (date, disponibilité), finance (marge, paiement), achat (capacité de

M2

réception) ; DG médiateur final
Avantages / inconvénients, écart de prix et KPI par rapport au prix général, écarts de délais

M2 (WOW 2)

Finance confirme la disponibilité budgétaire avant engagement

M1 (budget) + M2

BC (engagement) depuis les lignes de DA approuvées ; origine conservée ; ne crée aucun stock ;

M2

avenant / version
BL et BR (BR = BL en qualité et quantité)

M3

Commande manquante (RAL), blocage du paiement, bon de retour

M3 + M4

Produits non recevables → bon de retour (attestation de remise au livreur)

M3

Réclamation après usage : pop-up pré-rempli sur la ligne de BC, type, envoi par email au

M3

fournisseur
Rapprochement BC / BL / BR / facture (3-way match), tolérances, facture bloquée, exception

M4

motivée
Facture sans produits non payée ; produits reçus facturés avant paiement (exemple souris / clés

M4

USB)
Reliquat, surplus (option dans le système), paiement différé du surplus

M3 + M4

Facture HT / TVA / TTC, taux et prix historiques ; anti-doublon ; quantités déjà facturées

M4

Paiement partiel, affectation à plusieurs factures, statuts à payer / partiellement payée / soldée ;

M4

validation ≠ règlement
Retour fournisseur = sortie tracée ; avoir fournisseur

M3 + M4 + M5

Quarantaine (40aine) disponible en cas d'urgence

M5 (+ M3)

Stocks : réception, sortie, transfert, retour, rebut, ajustement ; réception validée = une seule

M5 + M3

entrée
Inventaire : comptage → rapprochement → approbation → mouvement correctif

M5

Ventes : devis → commande → réservation → livraison → facture → encaissement

M5 + M4

Le pro-forma devient la facture (lien conservé) ; détails prix / délais envoyés à la direction

M2 + M4

financière
Réception en commande manquante : blocage posé dès la réception, on ne paie pas les 10

M3 + M4

Toute action sensible autorisée, horodatée, auditée ; tout ce qui arrive entre dans le système

Socle RH (tous l'appellent)

Suite du projet RH : mêmes utilisateurs, départements, employés, hiérarchie, journal, notifications

Section 1 bis

7. Tableau de bord, KPI et démonstration
Responsable : Miangola (après le socle), chacun fournit ses indicateurs. Lecture seule (aucune modification depuis le dashboard). Page /dashboard.
KPI

Source

DA par statut, délai moyen de validation, DA servies par le stock (% évité d'achat)

M1

Économie réalisée (prix retenu vs prix moyen des offres), nombre moyen d'offres par consultation

M2

Taux de livraison conforme par fournisseur, RAL en cours, retards de livraison, réclamations

M3

Factures bloquées, montant à payer cette semaine, retards de paiement, encaissements attendus, trésorerie prévisionnelle

M4

Valeur du stock (CUMP), ruptures et articles sous seuil, valeur en quarantaine, écarts d'inventaire, CA ventes

M5

Budget par centre de coût : alloué / engagé / consommé

M1 + M2 + M4

WOW transversal : « fil d'Ariane » d'un achat
Depuis n'importe quel document (DA, BC, BR, facture, paiement), un bouton affiche toute la chaîne sous forme de graphe cliquable : DA → proforma → BC v1/v2 → BL → BR → bon de retour → facture → paiement, avec les mouvements de stock liés et le journal. Requête sur les clés
d'origine + rendu avec Mermaid.js ou vis-network. C'est la preuve visuelle de « une seule chaîne de données fiable ».

Scénario de démonstration de bout en bout
1. Le service Informatique demande 5 souris et 10 clés USB (DA 180 000 Ar) ; le chef de département approuve depuis l'email (WOW 1) ; 2 souris sont
en stock → dispatch, 3 souris et 10 clés à acheter.
2. La production signale la farine sous le seuil : DA automatique de 500 kg (WOW 5 bis).
3. L'acheteur consulte 3 minoteries via le portail fournisseur ; le comparateur recommande B ; la DG augmente le poids de l'urgence et choisit A
(WOW 2) ; BC PDF envoyé par email.
4. Livraison : 450 kg dont 20 kg abîmés → BR 430 kg, bon de retour 20 kg, RAL 70 kg ; photos et signature (WOW 3).
5. Facture de 500 kg reçue → feux rouges sur l'excédent, paiement bloqué (WOW 4) ; paiement partiel de la partie acceptée.
6. Sucre roux livré par erreur → quarantaine, puis libération d'urgence approuvée.
7. Inventaire mobile en fin de mois avec écart corrigé (WOW 5) ; vente de croissants à un client, facture et encaissement.
8. Le fil d'Ariane et le journal montrent toute l'histoire ; le dashboard affiche les KPI.

8. Planning par phases
Phase

Contenu

Qui

0 Cadrage

Valider les hypothèses avec l'enseignant (section 9), MCD des nouvelles tables reliées aux tables

Tous

RH, interfaces, branche achat-vente-stock depuis le SIRH
1 Socle

M1 extension du socle RH (rôles, centres de coût, budget, approbation, numérotation) ; M5

Miangola, Sandria en priorité ; les

StockQueryPort et MouvementStockService ; chacun crée ses tables et seeds

autres en parallèle avec stubs

2 Flux principal

DA + validation, consultation + BC, réception, facture + paiement, stock + ventes

Tous en parallèle

3 Intégration

Rapprochement 3 pièces réel, retours / avoirs, quarantaine, inventaire, scénario complet

Tous

4 Effets WOW et

WOW 1 à 5, PDF, emails, dashboard, tests, rapport

Tous

finitions
Règle d'or : le flux sans effet WOW d'abord ; chaque WOW a un repli (email indisponible → notification en base ; OCR indisponible → saisie manuelle ; scan indisponible
→ saisie clavier).

9. Points à valider avec l'enseignant
Seuils exacts : 100 000 Ar (chef comptable) du .txt ou N1 ≤ 1 M / N2 ≤ 5 M / N3 de la diapositive ? (les deux sont paramétrables, choisir les valeurs
de démo).
Ordre exact du circuit : hiérarchie → achat → finance → DG pour toutes les DA, ou la DG seulement au-delà d'un montant ?
Cas « 10 commandés, 20 livrés, 5 défectueux » : on garde 15 (10 payés normalement + 5 surplus payés plus tard) ? Le surplus est-il accepté par
défaut ?
Taux de TVA à utiliser (20 % présenté comme illustratif).
Méthode de valorisation du stock : CUMP ou FIFO ?
Diapositive 9 (probablement la réception) et le détail des diapositives ventes / stock / inventaire ne figurent pas dans les photos : à récupérer pour
compléter.
Faut-il une écriture comptable (journal achats / ventes / banque) ou s'arrête-t-on au paiement ?

10. Répartition du rapport final
Section

Responsable

1. Contexte, objectifs, principes

Miangola

2. Analyse du besoin (acteurs, documents, hypothèses)

Sedra

3. Modèle de données global (MCD / MLD)

Sandria

4. Workflows et états (DA, BC, réception, facture, inventaire, vente)

Mahery

5. Règles métier et cas limites

Larissa

6. Rôles et droits

Miangola

7. Effets WOW et architecture technique

Sedra et Mahery

8. Tests et résultats ; 9. Limites et améliorations

Tous

