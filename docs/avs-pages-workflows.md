# Achat-Vente-Stock — Inventaire des Pages & Workflows Utilisateurs

> **Source** : `Todo-complet-Achat-Vente-Stock.md` (v1.1 – 5 déc. 2026)  
> **Périmètre** : Modules M1 à M5, même application que le SIRH existant  
> **Conventions** : Thymeleaf + fragments (`layout.html`, `composants.html`), PWA pour mobile, SSE/WebSocket pour live

---

## 🗺️ Navigation Globale (Menu Principal)

| Section | Entrées de menu | Rôles concernés |
|---------|-----------------|-----------------|
| **Achats** | Demandes d'achat, Consultations, Bons de commande, Fournisseurs | ACHETEUR, CHEF_COMPTABLE, DIRECTEUR_FINANCIER, DIRECTION_GENERALE, DEMANDEUR |
| **Stock** | Articles, Dépôts, Mouvements, Quarantaine, Inventaires, Alertes rupture | MAGASINIER, PRODUCTION, ACHETEUR, DIRECTION_GENERALE |
| **Réception** | Bons de livraison, Bons de réception, Retours, Réclamations | MAGASINIER, ACHETEUR |
| **Facturation** | Factures fournisseur, Rapprochement 3 pièces, Échéancier, Paiements, Avoirs, Factures client, Encaissements | CHEF_COMPTABLE, DIRECTEUR_FINANCIER, CAISSIER, COMMERCIAL |
| **Ventes** | Devis, Commandes clients, Livraisons, Clients | COMMERCIAL, DIRECTION_GENERALE |
| **Administration** | Centres de coût, Budgets, Paramètres, Règles d'approbation, Rôles, Utilisateurs | ADMIN, DIRECTION_GENERALE |
| **Dashboard** | Onglet Achats / Stock / Trésorerie (KPI globaux) | Tous rôles (lecture selon droits) |
| **Validations** | Mes validations en attente (DA, BC, factures, ajustements) | Tous approbateurs |

---

## 📄 MODULE 1 — Demande d'Achat & Workflow Approbation

**Responsable** : Miangola  
**Package** : `mg.itu.rh.achat`  
**Migration** : V1000–V1099

### 📋 Pages (MVP)

| Page | Route | Description | Composants clés |
|------|-------|-------------|-----------------|
| **Liste DA** | `/da` | Table paginée, filtres (statut, demandeur, département, nature, dates), actions selon rôle | `DataTable`, `FilterBar`, badges statut |
| **Nouvelle DA** | `/da/nouvelle` | Formulaire multi-lignes (article/description libre, qté, prix estimé, nature MP/non-MP) | `DaForm`, `LignesEditor`, sélection centre de coût |
| **Détail DA** | `/da/{id}` | Vue complète : en-tête, lignes, frise chronologique (journal), documents joints, boutons action selon statut | `DaHeader`, `LignesTable`, `Timeline`, `DocumentList` |
| **Mes validations** | `/validations` | Liste unifiée des `approval_step` en `EN_ATTENTE` pour l'utilisateur connecté (DA, BC, factures, ajustements) | `ValidationCard`, boutons Approuver/Rejeter/Renvoyer |
| **Validation email (WOW 1)** | `/approbation/email?t=<jeton>` | Page publique (sans auth) : résumé DA, boutons Approuver/Rejeter, champ motif si rejet | `EmailValidationPage`, HMAC check, usage unique |

### 📋 Pages (Should / Could)

| Page | Route | Description |
|------|-------|-------------|
| **Jauge budgétaire live** | Inclus dans `/da/nouvelle`, `/da/{id}/edit` | Widget AJAX/Chart.js : alloué / engagé / consommé / reste + projection après DA |
| **Frise chronologique DA** | Onglet dans `/da/{id}` | Timeline verticale (journal_mouvement filtré) : qui, quoi, quand, commentaire |
| **Centres de coût** | `/admin/centres-cout` | CRUD complet (code, libellé, département RH parent, responsable) |
| **Budgets annuels** | `/admin/budgets` | CRUD par centre de coût + année : montant alloué, engagé/consommé calculés |
| **Règles d'approbation** | `/admin/regles-approbation` | Matrice paramétrable : type_doc (DA/BC/FACTURE), niveau, min/max, rôle requis, cumulatif |
| **Paramètres achats** | `/admin/parametres` | Seuil N1/N2/N3, cumulatif, TVA défaut, durée jeton email, délégation si absent |

### 🔄 Workflow DA — États & Transitions

```mermaid
stateDiagram-v2
    [*] --> BROUILLON : création
    BROUILLON --> SOUMISE : soumettre (demandeur)
    SOUMISE --> APPROUVEE : toutes validations OK
    SOUMISE --> REJETEE : un rejet (motif obligatoire)
    SOUMISE --> BROUILLON : renvoi (motif)
    APPROUVEE --> SERVIE_PAR_STOCK : stock dispo (M5 dispatch)
    APPROUVEE --> EN_CONSULTATION : stock insuffisant → M2
    SERVIE_PAR_STOCK --> COMMANDEE : lignes restantes → BC (M2)
    EN_CONSULTATION --> COMMANDEE : BC généré (M2)
    COMMANDEE --> CLOTUREE : tout reçu + facturé
    BROUILLON --> ANNULEE : annuler (demandeur/admin)
    SOUMISE --> ANNULEE : annuler (admin)
    APPROUVEE --> ANNULEE : annuler (admin, si pas encore commandé)
```

#### Règles de validation (calculées via `regle_approbation` + `ApprobationService`)

| Montant estimé | Niveaux (cumulatif si paramètre) | Rôles types |
|----------------|-----------------------------------|-------------|
| ≤ 100 000 Ar | N1 seul | CHEF_COMPTABLE (ou chef hiérarchique) |
| 100 001 – 1 000 000 Ar | N1 + N2 | + DIRECTEUR_FINANCIER / CHEF_SERVICE |
| > 1 000 000 Ar | N1 + N2 + N3 | + DIRECTION_GENERALE |

> **Paramètres** : `SEUIL_N1`, `SEUIL_N2`, `SEUIL_N3`, `APPROBATION_CUMULATIVE` dans `parametre_systeme`

#### Droits par rôle sur DA

| Action | DEMANDEUR (créateur) | APPROBATEUR (selon niveau) | ACHETEUR | ADMIN/DG |
|--------|----------------------|----------------------------|----------|----------|
| Créer | ✅ (si nature MP → ACHETEUR/PRODUCTION seulement) | ❌ | ✅ | ✅ |
| Modifier (BROUILLON) | ✅ | ❌ | ✅ | ✅ |
| Soumettre | ✅ | ❌ | ❌ | ✅ |
| Approuver/Rejeter/Renvoyer | ❌ (jamais créateur) | ✅ (si niveau courant) | ❌ | ✅ (DG force) |
| Voir tout | ✅ (ses DA) | ✅ (en attente) | ✅ (toutes) | ✅ |
| Dispatch stock | ❌ | ❌ | ✅ | ✅ |

---

## 📄 MODULE 2 — Fournisseurs, Consultation & Bon de Commande

**Responsable** : Sedra  
**Package** : `mg.itu.rh.fournisseur`, `.consultation`, `.boncommande`  
**Migration** : V1100

### 📋 Pages (MVP)

| Page | Route | Description |
|------|-------|-------------|
| **Liste fournisseurs** | `/fournisseurs` | CRUD : code, raison sociale, NIF, STAT, email, téléphone, adresse, délai paiement défaut, note qualité, actif |
| **Fiche fournisseur** | `/fournisseurs/{id}` | Onglets : Infos, Articles (dernier prix, délai moyen), Historique BC, Pro-formas, Réclamations |
| **Liste consultations** | `/consultations` | Filtres : DA origine, statut, dates. Depuis DA approuvée → bouton « Lancer consultation » |
| **Détail consultation** | `/consultations/{id}` | En-tête (DA, dates, statut), onglets : Fournisseurs consultés, Pro-formas reçus, Proposition moteur |
| **Saisie pro-forma** | `/consultations/{id}/proformas/nouveau?fournisseur=` | Formulaire lignes (reprise lignes DA) : qté, prix unitaire, TVA, délai livraison, délai paiement, conditions, pièce jointe PDF |
| **Moteur de proposition** | `/consultations/{id}/proposition` | Classement auto (règles 1-4), radar Chart.js (WOW 2), curseurs priorités DG, avantages/inconvénients, écarts |
| **Circuit décision** | `/consultations/{id}/decision` | Workflow : Achat → Finance (budget/marge/paiement) → DG (médiateur, peut forcer URGENT/PAS_MAINTENANT) |
| **Bon de commande** | `/bon-commande/{id}` | Généré depuis proposition validée : fusion multi-DA possible, versioning (avenant = v+1), PDF + QR |

### 📋 Pages (Should / Could)

| Page | Route | Description |
|------|-------|-------------|
| **Comparateur offres WOW 2** | `/consultations/{id}/comparateur` | 3 offres côte à côte, radar interactif, curseurs poids, phrase générée |
| **Portail fournisseur** | `/fournisseur/consultation/{token}` | Page publique (jeton HMAC) : saisie pro-forma par le fournisseur lui-même, upload PDF |
| **Avenants BC** | `/bon-commande/{id}/avenant` | Comparaison v1/v2, révalidation si montant/délai changent |
| **Historique prix** | `/fournisseurs/{id}/historique-prix` | Par article : graphique évolution prix, dernier prix, prix moyen |

### 🔄 Workflow Consultation → BC

```mermaid
stateDiagram-v2
    [*] --> OUVERTE : lancement (acheteur, min 3 fournisseurs)
    OUVERTE --> CLOTUREE : date limite atteinte ou 3+ réponses
    CLOTUREE --> ATTRIBUEE : proposition validée Finance + DG
    ATTRIBUEE --> BC_GENERE : génération BC depuis pro-forma retenu
    BC_GENERE --> BROUILLON : brouillon BC
    BROUILLON --> SOUMIS : soumission validation
    SOUMIS --> APPROUVE : validation (seuils regle_approbation type BC)
    APPROUVE --> ENVOYE : envoi fournisseur (email + PDF QR)
    ENVOYE --> PARTIELLEMENT_RECU : réception partielle (M3)
    PARTIELLEMENT_RECU --> RECU : tout reçu
    RECU --> CLOTURE : tout facturé + payé
    [*] --> ANNULE : à tout moment (motif)
    APPROUVE --> BROUILLON : avenant (version+1) si modif
```

#### Règles moteur de proposition (MoteurPropositionService)

1. **Écart prix > SEUIL_ECART_PRIX_PCT (1%)** → moins cher proposé
2. **Prix égal (écart ≤ seuil)** → livraison la plus tôt
3. **Prix + livraison égaux** → paiement le plus tard (60j vs comptant)
4. **Cas mixte** → score pondéré min-max : prix, délai livraison, délai paiement, qualité, capacité réception
   - Poids définis par : Demandeur (date/disponibilité), Finance (marge/paiement), Achat (réception), DG (trancher)

---

## 📄 MODULE 3 — Réception, Reliquats, Retours & Réclamations

**Responsable** : Mahery  
**Package** : `mg.itu.rh.reception`, `.retour`, `.reclamation`  
**Migration** : V1200

### 📋 Pages (MVP)

| Page | Route | Description |
|------|-------|-------------|
| **Liste réceptions** | `/receptions` | Filtres : BC, fournisseur, dépôt, statut, dates. Bouton « Nouvelle réception » |
| **Nouvelle réception (depuis BC)** | `/receptions/nouvelle?bc={id}` | Pré-rempli depuis BC : lignes, qtés attendues (commandé - déjà reçu), dépôt |
| **Saisie BL fournisseur** | Étape 1 de réception | Numéro BL fournisseur, date livraison, livreur, signature (canvas/document) |
| **Bon de réception (BR)** | `/receptions/{id}/br` | Ligne par ligne : qté livrée, acceptée, refusée, quarantaine, surplus, motif écart, lot, péremption |
| **Validation BR** | POST `/receptions/{id}/valider` | Appel `MouvementStockService.entrer(RECEPTION)` + `entrer(QUARANTAINE)` → stock mis à jour une seule fois |
| **Bon de retour** | `/retours/nouveau?br={id}&lignes=` | Produits non recevables remis au livreur : qté, motif (MAUVAIS_ETAT/NON_CONFORME/SURPLUS/AUTRE) |
| **Surplus** | Option dans BR | Si `ACCEPTER_SURPLUS=true` + `SURPLUS_MAX_PCT` : surplus payé plus tard / renégocié ; sinon retour auto |
| **Réclamations** | `/reclamations` | Depuis fiche BC ligne : pop-up pré-rempli (BC, ligne, article, fournisseur), type, description, photos → email fournisseur |

### 📋 Pages (Should / Could)

| Page | Route | Description |
|------|-------|-------------|
| **Rapprochement BC/BL/BR** | `/receptions/{id}/rapprochement` | Vue 3 colonnes, anomalies en rouge (qté, prix, qualité) |
| **Alertes retard livraison** | `/receptions/alertes-retard` | BC `ENVOYE`/`PARTIELLEMENT_RECU` avec date prévue dépassée + RAL > 0 → relance email |
| **Réception mobile WOW 3** | `/mobile/reception/{bcId}?token=` | PWA : scan QR BC → lignes pré-remplies, gros boutons +/−, photo (capture), signature tactile → PDF BR/retour |
| **Réclamation auto WOW 3bis** | Email fournisseur + lien réponse sécurisé | Photos en PJ, réponse (avoir/remplacement/refus) → note qualité fournisseur (M2) |

### 🔄 Workflow Réception

```mermaid
stateDiagram-v2
    [*] --> BL_SAISI : saisie BL fournisseur
    BL_SAISI --> BR_BROUILLON : saisie quantités ligne par ligne
    BR_BROUILLON --> BR_VALIDE : validation réceptionnaire
    BR_VALIDE --> STOCK_MIS_A_JOUR : M5.entrer(RECEPTION|QUARANTAINE) une seule fois
    BR_VALIDE --> BON_RETOUR : si qte_refusee > 0
    BR_VALIDE --> SURPLUS : si qte_surplus > 0 et option active
    BON_RETOUR --> SORTIE_STOCK : si déjà entré (M5.sortir(RETOUR_FOURNISSEUR))
    SURPLUS --> PAIEMENT_DIFFERE : suivi spécifique M4
    [*] --> RECLAMATION : après usage, sur ligne BC reçue
    RECLAMATION --> ENVOYEE : email fournisseur + photos
    ENVOYEE --> REPONDUE : réponse fournisseur (lien sécurisé)
    REPONDUE --> CLOTUREE : avoir/remplacement/refus notifié
```

#### Règles métier clés

- Réception seulement sur BC `ENVOYE` ou `PARTIELLEMENT_RECU`
- `qte_livree = qte_acceptee + qte_refusee + qte_quarantaine (+ qte_surplus)` → tout écart = motif obligatoire
- Double validation BR refusée (stock inchangé 2e fois)
- RAL = qté commandée - qté acceptée cumulée (calculé, jamais stocké)
- Réclamation : qté ≤ qté acceptée, seulement sur ligne BC déjà reçue

---

## 📄 MODULE 4 — Factures, Rapprochement 3 Pièces, Paiements & Trésorerie

**Responsable** : Larissa  
**Package** : `mg.itu.rh.facturation`, `.paiement`, `.tresorerie`  
**Migration** : V1300

### 📋 Pages (MVP)

| Page | Route | Description |
|------|-------|-------------|
| **Factures fournisseur** | `/factures-fournisseur` | Liste + saisie : lié BC + pro-forma retenu, anti-doublon (fournisseur + numéro unique), calcul HT/TVA/TTC |
| **Rapprochement 3 pièces** | `/factures-fournisseur/{id}/rapprochement` | **WOW 4** : 3 colonnes (BC | Réception | Facture), feux tricolores par ligne (vert/orange/rouge/bleu exception) |
| **Exception rapprochement** | Modal dans rapprochement | Motif obligatoire, autorisé par Finance → feu bleu « exception autorisée par X » |
| **Échéancier** | `/echeancier` | Factures à payer cette semaine/mois : date échéance = date facture/réception + délai paiement BC |
| **Paiements** | `/paiements` | Décaissements : modes (ESPECES/CHEQUE/VIREMENT/MOBILE_MONEY), affectation multi-factures, partiels |
| **Avoirs fournisseur** | `/avoirs-fournisseur` | Suite retour/réclamation : imputation sur factures suivantes |
| **Factures client** | `/factures-client` | Depuis livraison client (M5) : HT/TVA/TTC, statuts validation/reglement distincts |
| **Encaissements** | `/encaissements` | Encaissements partiels, affectation multi-factures clients |

### 📋 Pages (Should / Could)

| Page | Route | Description |
|------|-------|-------------|
| **Balance âgée fournisseurs** | `/factures-fournisseur/balance-agee` | Par fournisseur : non dû, <30j, 30-60j, 60-90j, >90j |
| **Balance âgée clients** | `/factures-client/balance-agee` | Idem + relances auto (J+7, J+15, J+30) |
| **Trésorerie prévisionnelle WOW 4bis** | `/tresorerie/prevision` | Courbe 60j (Chart.js) : décaissements (échéances fournisseurs) + encaissements (factures clients), jours rouges si solde négatif |
| **OCR facture WOW 4bis** | `/factures-fournisseur/ocr` | Drag & drop PDF/photo → extraction (Python FastAPI + Tesseract/pdfplumber) → pré-remplissage |

### 🔄 Workflow Facture Fournisseur

```mermaid
stateDiagram-v2
    [*] --> SAISIE : saisie manuelle ou OCR
    SAISIE --> RAPPROCHEE : rapprochement 3 pièces OK (tout vert)
    SAISIE --> BLOQUEE : écart prix/qté > tolérance (feu rouge)
    BLOQUEE --> RAPPROCHEE : exception Finance (motif + feu bleu)
    RAPPROCHEE --> VALIDEE : validation (approbateur ≠ saisie, regle_approbation type FACTURE)
    VALIDEE --> A_PAYER : en attente échéance
    A_PAYER --> PARTIELLEMENT_PAYEE : paiement partiel (affectation ≤ reste)
    PARTIELLEMENT_PAYEE --> SOLDEE : tout payé
    VALIDEE --> SOLDEE : paiement total immédiat
    SOLDEE --> AVOIR : correction via avoir fournisseur
    [*] --> ANNULEE : annulation (motif, si pas payée)
```

#### Règles métier clés

- **Anti-doublon** : `UNIQUE(fournisseur_id, numero_fournisseur)`
- **Qté facturée cumulée ≤ qté acceptée (+ surplus accepté)** → sinon blocage excédent
- **Tolérances** : `TOLERANCE_PRIX_PCT (2%)`, `TOLERANCE_QTE_PCT (0%)` → hors seuil = BLOQUEE
- **Validation ≠ Règlement** : deux personnes différentes
- **Paiement impossible** sur facture non `VALIDEE`
- **Facture `SOLDEE` non modifiable** → correction par avoir
- **Cas cours** : 55 acceptées / 60 facturées → 5 bloquées ; souris/clés USB reçues séparément → paiement seulement quand tout reçu

---

## 📄 MODULE 5 — Stocks, Quarantaine, Inventaire & Ventes

**Responsable** : Sandria  
**Package** : `mg.itu.rh.stock`, `.inventaire`, `.vente`  
**Migration** : V1400

### 📋 Pages (MVP)

| Page | Route | Description |
|------|-------|-------------|
| **Articles** | `/articles` | CRUD : code, code-barres, libellé, catégorie, type (MP/FOURNITURE/PRODUIT_FINI), unité, stock min/max, prix vente, TVA, actif |
| **Dépôts** | `/depots` | CRUD : code, libellé, type (MAGASIN/PRODUCTION/QUARANTAINE), emplacements optionnels |
| **Fiche stock article** | `/stock/{articleId}` | Physique, réservé, commandé, quarantaine, **disponible**, CUMP, graphique évolution (Chart.js) |
| **Mouvements stock** | `/stock/mouvements` | Liste + saisie manuelle (sortie service, transfert, retour, rebut, ajustement motivé) — jamais sans document |
| **Quarantaine** | `/stock/quarantaine` | Produits peu conformes : qté, motif, origine, statut (EN_QUARANTAINE/LIBEREE/REBUTEE), libération urgence (approbation) |
| **Inventaires** | `/inventaires` | Ouverture (qté théoriques figées) → comptage → rapprochement → approbation → mouvements correctifs |
| **Ventes — Devis** | `/devis` | CRUD devis + lignes (article, qté, prix, TVA), conversion en commande |
| **Ventes — Commandes clients** | `/commandes` | Réservation stock (bloque dispo), statut, conversion en livraison |
| **Ventes — Livraisons** | `/livraisons` | Sortie stock (≤ qté commandée), génération facture client (M4) |

### 📋 Pages (Should / Could)

| Page | Route | Description |
|------|-------|-------------|
| **Seuil minimum → DA auto** | Job planifié + `/stock/alertes-rupture` | Conso moyenne 30j → jours restants → `DemandeAchatService.creerAutomatique()` (M1) + notif/email |
| **Gestion lots / péremption (FEFO)** | `/stock/lots` | Farine, beurre : lot, date péremption, sortie FEFO |
| **Inventaire mobile WOW 5** | `/mobile/inventaire/{inventaireId}?token=` | PWA multi-utilisateurs : scan code-barres/QR étiquette, saisie qté, SSE tableau responsable (écarts couleur + valeur Ar) |
| **Étiquettes QR** | `/stock/etiquettes/pdf` | Génération PDF (ZXing) : QR article + QR emplacement |
| **Fil d'Ariane transversal** | Bouton sur tout document | Graphe cliquable Mermaid.js/vis-network : DA → proforma → BC v1/v2 → BL → BR → retour → facture → paiement + mouvements stock + journal |

### 🔄 Workflow Stock — Mouvements

```mermaid
stateDiagram-v2
    [*] --> ENTREE_RECEPTION : M3 validation BR (RECEPTION, QUARANTAINE)
    [*] --> ENTREE_AJUSTEMENT : ajustement positif (approbation si > seuil)
    [*] --> SORTIE_SERVICE : dispatch DA (M1) ou sortie production
    [*] --> SORTIE_TRANSFERT : transfert entre dépôts
    [*] --> SORTIE_RETOUR_FOURNISSEUR : M3 bon retour
    [*] --> SORTIE_RETOUR_CLIENT : retour client (M5)
    [*] --> SORTIE_REBUT : rebut (approbation si valeur > seuil)
    [*] --> SORTIE_LIVRAISON : M5 livraison client (sortie stock)
    [*] --> QUARANTAINE_ENTREE : M3 réception non-conforme
    QUARANTAINE_ENTREE --> QUARANTAINE_LIBERATION : approbation (motif + décideur ≠ demandeur)
    QUARANTAINE_ENTREE --> QUARANTAINE_REBUT : décision rebut
```

#### Règles métier clés

- **Pas de stock négatif** (sauf paramètre `STOCK_NEGATIF_AUTORISE=true`)
- **Chaque mouvement = document d'origine** (`document_type` + `document_id` + `ligne_id`)
- **Seule RECEPTION (M3) entre les achats** — BC ne touche pas au stock physique
- **Quarantaine non dispo** — libération = approbation (décideur ≠ demandeur)
- **Ajustement/Rebut > SEUIL_APPROBATION_AJUSTEMENT (200k Ar)** → `ApprobationService`
- **Inventaire ouvert** : mouvements sur dépôt bloqués ou signalés
- **Réservation** bloque dispo pour commande client ; livraison ≤ qté commandée
- **CUMP** recalculé à chaque entrée (`stock_valorisation` mis à jour même transaction)

### 🔄 Workflow Ventes

```mermaid
stateDiagram-v2
    [*] --> DEVIS : création commercial
    DEVIS --> COMMANDE_CLIENT : acceptation client
    COMMANDE_CLIENT --> RESERVE : réservation stock (M5)
    RESERVE --> LIVRAISON : préparation + sortie stock
    LIVRAISON --> FACTURE_CLIENT : M4 génération auto
    FACTURE_CLIENT --> ENCAISSEMENT : paiement (partiel/total)
    COMMANDE_CLIENT --> ANNULEE : annulation (libération réservation)
    LIVRAISON --> RETOUR_CLIENT : retour → entrée stock + avoir client
```

---

## 📱 Pages Mobile / PWA (WOW)

| Page | Module | Accès | Fonctionnalités clés |
|------|--------|-------|---------------------|
| **Validation DA par email** | M1 | `/approbation/email?t=` (jeton HMAC 48h, usage unique) | Résumé DA, boutons Approuver/Rejeter, motif si rejet, SSE live sur `/da/{id}/flux` |
| **Réception mobile** | M3 | `/mobile/reception/{bcId}?token=` (QR BC) | Scan QR, lignes pré-remplies, gros boutons +/−, photo (capture), signature canvas → PDF BR/retour |
| **Inventaire mobile** | M5 | `/mobile/inventaire/{id}?token=` (QR étiquette) | Scan code-barres/QR, saisie qté, multi-utilisateurs simultanés, SSE tableau responsable |
| **Portail fournisseur** | M2 | `/fournisseur/consultation/{token}` | Saisie pro-forma par fournisseur, upload PDF, pas de ressaisie acheteur |

> **Technique commune** : `html5-qrcode` (scan), `signature_pad.js` (signature), `Server-Sent Events` (`/flux` endpoints), `DocumentService` (stockage photos/signatures), `PdfService` (génération PDF), `NotificationService` (emails)

---

## 📊 Dashboard — Onglets & KPI (Section 7)

| Onglet | KPI | Source |
|--------|-----|--------|
| **Achats** | DA par statut, délai moyen validation, % DA servies par stock (économie achat) | M1 |
| **Achats** | Économie réalisée (prix retenu vs prix moyen offres), nb moyen offres/consultation | M2 |
| **Réception** | Taux livraison conforme/fournisseur, RAL en cours, retards livraison, nb réclamations | M3 |
| **Facturation** | Factures bloquées, montant à payer cette semaine, retards paiement, encaissements attendus, trésorerie prévisionnelle | M4 |
| **Stock** | Valeur stock (CUMP), ruptures/sous-seuil, valeur quarantaine, écarts inventaire, CA ventes | M5 |
| **Budget** | Par centre de coût : alloué / engagé / consommé / reste | M1+M2+M4 |

> **Lecture seule** — aucune modification depuis le dashboard. Page `/dashboard` (existant RH étendu).

---

## 🔐 Matrice Droits / Pages (Résumé)

| Page / Action | DEMANDEUR | ACHETEUR | MAGASINIER | PRODUCTION | CHEF_COMPTABLE | DIR_FIN | DG | COMMERCIAL | CAISSIER | ADMIN |
|---------------|-----------|----------|------------|------------|----------------|---------|----|------------|----------|-------|
| DA créer (non-MP) | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| DA créer (MP) | ❌ | ✅ | ❌ | ✅ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| DA soumettre | ✅ (ses) | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| DA valider (niveau) | ❌ | ❌ | ❌ | ❌ | ✅ (N1) | ✅ (N2) | ✅ (N3/force) | ❌ | ❌ | ✅ |
| Consultation lancer | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| Pro-forma saisir | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ |
| Proposition valider | ❌ | ✅ | ❌ | ❌ | ✅ | ✅ | ✅ | ❌ | ❌ | ✅ |
| BC générer/versionner | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| BL/BR saisir | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| Retour/quarantaine | ❌ | ✅ | ✅ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| Facture fournisseur saisir | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ | ✅ | ❌ | ❌ | ✅ |
| Rapprochement/exception | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ | ✅ | ❌ | ❌ | ✅ |
| Paiement valider | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ | ❌ | ✅ | ✅ |
| Article/Stock CRUD | ❌ | ✅ | ✅ | ✅ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| Inventaire ouvrir/clôturer | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |
| Devis/Commande client | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ | ❌ | ✅ |
| Livraison client | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ✅ | ✅ | ❌ | ✅ |
| Admin (centres, budgets, règles, rôles) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ✅ |

---

## 🧭 Parcours Utilisateurs Types (User Journeys)

### 1. Demandeur (ex. Informatique) — Besoin non-MP (souris, clés USB)
```
1. /da/nouvelle → saisit 5 souris + 10 clés USB, centre de coût, justification, date souhaitée
2. Soumet → DA = SOUMISE
3. Reçoit email validation (WOW 1) → chef département clique « Approuver » sur mobile
4. DA = APPROUVEE → acheteur vérifie stock (M5) → 2 souris dispo
5. Dispatch 2 souris (M5) → DA lignes : 2 SERVIE_PAR_STOCK, 3 + 10 EN_CONSULTATION
6. Acheteur lance consultation 3 fournisseurs → pro-formas → proposition → BC
7. Livraison → réception (WOW 3 mobile) → facture → rapprochement (WOW 4) → paiement
8. Fil d'Ariane : DA → BC → BL → BR → Facture → Paiement + stock
```

### 2. Production — Besoin MP (farine) sous seuil
```
1. Job planifié (WOW 5bis) : conso 30j → 4 jours restants → DA auto 500 kg farine (demandeur = service achat)
2. Acheteur : stock magasinier ? non → consultation 3 minoteries (portail fournisseur WOW 2bis)
3. Comparateur (WOW 2) : DG ajuste curseurs urgence → choisit minoterie A
4. BC PDF + QR emailed → livraison 450 kg (20 kg abîmés)
5. Réception mobile (WOW 3) : BR 430 kg, retour 20 kg, RAL 70 kg, photos + signature
6. Facture 500 kg → feux rouges (WOW 4) → paiement partiel 430 kg
7. Sucre roux erreur → quarantaine → libération urgence approuvée
```

### 3. Magasinier — Réception au quotidien
```
1. Scan QR BC imprimé (WOW 3) → ouverture /mobile/reception pré-remplie
2. Gros boutons +/− pour qtés, photo sacs abîmés, signature livreur sur écran
3. Valide → BR PDF + bon retour PDF générés, stock mis à jour live sur tableau
4. Si écart → motif obligatoire, bon retour auto si refus
```

### 4. Comptable — Rapprochement factures
```
1. /factures-fournisseur/{id}/rapprochement → 3 colonnes BC | BR | Facture
2. Feux : vert (OK), orange (écart ≤ tolérance), rouge (bloqué)
3. Ligne rouge → bouton « Exception » → motif Finance → feu bleu
4. Bouton « Payer » grisé tant que rouge présent
5. Paiement partiel multi-factures → affectation → statut PARTIELLEMENT_PAYEE
```

### 5. Commercial — Vente croissants
```
1. /devis/nouveau → client, lignes (croissants, pains), prix vente, TVA
2. Client accepte → commande → réservation stock (bloque dispo)
3. /livraisons → préparation, sortie stock (M5), BL client
4. Facture client auto (M4) → encaissement (espèces/chèque/virement/mobile)
```

---

## 📂 Structure des Templates Thymeleaf (Proposée)

```
src/main/resources/templates/
├── achat/
│   ├── da/
│   │   ├── liste.html
│   │   ├── form.html
│   │   ├── detail.html
│   │   ├── frise.html (fragment)
│   │   └── validation-email.html (public, WOW 1)
│   ├── consultation/
│   │   ├── liste.html
│   │   ├── detail.html
│   │   ├── proforma-form.html
│   │   ├── proposition.html (WOW 2 radar)
│   │   └── portail-fournisseur.html (public)
│   └── bon-commande/
│       ├── detail.html
│       ├── avenant.html
│       └── pdf.html (QR)
├── reception/
│   ├── liste.html
│   ├── form.html (BL + BR)
│   ├── detail.html
│   ├── retour-form.html
│   ├── reclamation.html
│   ├── rapprochement.html
│   └── mobile/
│       └── reception.html (WOW 3 PWA)
├── facturation/
│   ├── fournisseur/
│   │   ├── liste.html
│   │   ├── form.html
│   │   ├── rapprochement.html (WOW 4 feux)
│   │   └── ocr.html (WOW 4bis)
│   ├── echeancier.html
│   ├── paiement.html
│   ├── avoir.html
│   ├── client/
│   │   ├── liste.html
│   │   └── encaissement.html
│   └── tresorerie/
│       └── prevision.html (WOW 4bis Chart.js 60j)
├── stock/
│   ├── article/
│   │   ├── liste.html
│   │   ├── form.html
│   │   └── fiche.html (CUMP, graphique)
│   ├── depot/
│   │   ├── liste.html
│   │   └── form.html
│   ├── mouvement/
│   │   ├── liste.html
│   │   └── form.html
│   ├── quarantaine/
│   │   ├── liste.html
│   │   └── liberation.html
│   ├── inventaire/
│   │   ├── liste.html
│   │   ├── ouverture.html
│   │   ├── comptage.html
│   │   ├── rapprochement.html
│   │   └── mobile/
│   │       └── inventaire.html (WOW 5 PWA)
│   └── etiquettes/
│       └── pdf.html (QR ZXing)
├── vente/
│   ├── devis/
│   │   ├── liste.html
│   │   ├── form.html
│   │   └── detail.html
│   ├── commande/
│   │   ├── liste.html
│   │   └── detail.html
│   ├── livraison/
│   │   ├── liste.html
│   │   └── form.html
│   └── client/
│       ├── liste.html
│       └── form.html
├── admin/
│   ├── centre-cout/
│   │   ├── liste.html
│   │   └── form.html
│   ├── budget/
│   │   ├── liste.html
│   │   └── form.html
│   ├── regles-approbation.html
│   └── parametres.html
├── validation/
│   └── mes-validations.html (unifié DA/BC/Facture/Ajustement)
├── dashboard/
│   └── index.html (onglets Achats/Stock/Trésorerie + KPI)
└── fragments/
    ├── layout.html (existant RH)
    ├── composants.html (existant RH)
    ├── da-lignes-editor.html
    ├── timeline.html (frise)
    ├── validation-card.html
    ├── stock-jauge.html (WOW 1bis)
    ├── radar-chart.html (WOW 2)
    ├── feux-rapprochement.html (WOW 4)
    └── sse-flux.html (connexion SSE générique)
```

---

## 🔧 Endpoints API / AJAX (pour WOW & Live)

| Endpoint | Méthode | Usage |
|----------|---------|-------|
| `/da/{id}/flux` | GET (SSE) | Mise à jour live frise DA (WOW 1) |
| `/da/jauge-budget` | GET (AJAX) | Jauge budgétaire live (WOW 1bis) |
| `/consultations/{id}/classement` | GET (JSON) | Moteur proposition + curseurs (WOW 2) |
| `/mobile/reception/{bcId}/valider` | POST | Réception mobile → PDF + stock (WOW 3) |
| `/mobile/inventaire/{id}/compter` | POST (SSE) | Comptage multi-utilisateurs live (WOW 5) |
| `/factures-fournisseur/{id}/rapprochement` | GET (JSON) | Lignes 3 colonnes + feux (WOW 4) |
| `/factures-fournisseur/ocr` | POST (multipart) | Upload PDF → extraction JSON (WOW 4bis) |
| `/tresorerie/prevision/60j` | GET (JSON) | Courbe trésorerie (WOW 4bis) |
| `/stock/{articleId}/disponible` | GET (JSON) | `StockQueryPort.disponible()` pour M1/M2 |
| `/approbation/email` | GET/POST | Validation par jeton (WOW 1) |
| `/fournisseur/consultation/{token}` | GET/POST | Portail fournisseur (WOW 2bis) |

---

## 📝 Notes d'Implémentation

1. **Fragments réutilisables** : `timeline.html`, `validation-card.html`, `stock-jauge.html`, `radar-chart.html`, `feux-rapprochement.html`, `sse-flux.html`
2. **SSE Controller générique** : `SseFluxController` avec `@EventListener` sur événements métier (`DaValideeEvent`, `BrValideeEvent`, `FactureBloqueeEvent`, `InventaireCompteEvent`)
3. **PWA** : `manifest.webmanifest` + `service-worker.js` (existant RH) → ajouter scopes `/mobile/**`, `/approbation/email`, `/fournisseur/consultation/**`
4. **QR Codes** : `JetonQrService` (existant RH) → réutiliser pour BC, étiquettes stock, inventaire
5. **PDF** : `ContratPdfService` (existant) → étendre pour BC, BR, factures, inventaire, étiquettes
6. **Email templates** : nouveaux sous `templates/mail/achat/` (DA validation, BC envoi, relance fournisseur, réclamation, paiement)
7. **Jobs planifiés** : `@Scheduled` dans chaque module (alerte rupture, DA auto, relance retard, expiration pro-forma, relance client)

---

> **Prochaine étape** : Valider cette liste avec l'équipe → créer les branches Git par module → démarrer Phase 0 (MCD + interfaces) puis Phase 1 (M1 socle + M5 StockQueryPort).