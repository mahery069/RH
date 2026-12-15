# Test manuel complet — Flux Achat-Vente-Stock (M1 à M5)

Ce guide suit le parcours complet du flux achat-vente-stock, de la demande à la livraison et au paiement. À chaque étape, regardez le résultat affiché avant de continuer. Utilisez `http://localhost:8080` comme adresse de base.

## Avant de commencer

1. Démarrez l'application.
2. Chargez les données de test complètes depuis la racine du projet :

   ```bash
   PGPASSWORD=postgres psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d rh \
     -f src/main/resources/db/migration/seed_test_complet.sql
   ```

3. Ouvrez <http://localhost:8080/login>.

Comptes du jeu de test — mot de passe commun : **`Passw0rd!`**

| Quand le guide dit de se connecter comme… | Login |
|---|---|
| Demandeur Informatique | `demandeur-info` |
| Chef de département | `chef-dept` |
| Acheteur | `acheteur` |
| DG | `dg` |
| Magasinier | `magasinier` |
| Commercial | `commercial` |
| Comptable | `comptable` |

Données principales déjà chargées :
- Articles : souris (`SOU001`, 2 en stock), clés USB (`CLE001`, 0 en stock), farine T55 (`FAR001`, 200 kg), sucre blanc (`SUC001`, 120 kg), croissants (`CRO001`, 100 pièces)
- Dépôts : Magasin, Production, Quarantaine
- Fournisseurs : Minoterie A, Minoterie B, Minoterie C
- Clients : Boulangerie A
- Budget : centre de coût Informatique (alloué 1 000 000 Ar, engagé 0, consommé 0)

---

## Scénario 1 — Demande non matière première avec dispatch stock

### Étape 1.1 — Créer une demande d'achat (DA)

1. Connectez-vous comme **Demandeur Informatique**.
2. Dans le menu **Achats**, cliquez **Nouvelle demande**.
3. Saisissez :
   - Centre de coût : **Informatique**
   - Motif : `TEST-COMPLET souris et clés USB`
   - Ajoutez une ligne :
     - Article : **Souris**
     - Quantité : `5`
     - Prix unitaire estimé : `10 000`
   - Ajoutez une seconde ligne :
     - Article : **Clé USB**
     - Quantité : `10`
     - Prix unitaire estimé : `13 000`
4. Cliquez **Soumettre la demande**.

**Attendu :** la DA est créée avec statut `EN_ATTENTE`, montant total 180 000 Ar. Le demandeur ne peut pas approuver sa propre demande.

### Étape 1.2 — Approbation hiérarchique

1. Déconnectez-vous et connectez-vous comme **Chef de département**.
2. Dans le menu **Achats**, cliquez **Demandes à approuver**.
3. Repérez la DA `TEST-COMPLET souris et clés USB`.
4. Vérifiez le montant (180 000 Ar < 100 000 Ar seuil N1).
5. Cliquez **Approuver**, motif `TEST-COMPLET validation chef`, puis **Confirmer**.

**Attendu :** la DA passe à `APPROUVEE_N1`. Le journal d'audit enregistre l'action avec horodatage.

### Étape 1.3 — Dispatch du stock disponible (par l'acheteur)

1. **Déconnectez-vous** et connectez-vous comme **Acheteur** (login: `acheteur`, mot de passe: `Passw0rd!`).
2. Dans le menu **Achats**, cliquez **Demandes d'achat**.
3. Cliquez sur la DA `TEST-COMPLET souris et clés USB` (statut `APPROUVEE`).
4. Cliquez sur le bouton **"Contrôler le stock et dispatcher"**.
5. Le système vérifie le stock disponible et sert ce qui peut l'être.

**Attendu :**
- La DA passe au statut `EN_CONSULTATION` (car il reste des articles à acheter).
- Les lignes montrent les quantités servies par le stock et les quantités à acheter :
  - 2 souris servies par le stock (statut ligne `SERVIE`)
  - 3 souris + 10 clés USB à acheter (statut ligne `A_ACHETER`)
- Le stock de souris passe de 2 à 0 (sortie de stock créée).

**Note :** Les 2 souris servies par le stock sont immédiatement disponibles pour le demandeur. Les 3 souris + 10 clés USB restants seront traités dans le **Scénario 3** (consultation fournisseurs et bon de commande).

---

## Scénario 2 — Demande automatique matière première (seuil de rupture)

### Étape 2.1 — Configurer le seuil de farine

1. Connectez-vous comme **Magasinier**.
2. Dans **Achats et stock**, cliquez **Articles et dépôts**.
3. Modifiez l'article **Farine T55**.
4. Mettez le stock minimum à `999` et enregistrez.

### Étape 2.2 — Déclencher l'alerte et la DA automatique

1. Dans le menu **Achats et stock**, cliquez **Alertes de rupture**.
2. Vérifiez que la farine apparaît **Sous le seuil** avec disponible 200 kg, seuil 999 kg.

**Attendu :**
- Le système affiche l'alerte de rupture avec le stock actuel (200 kg) et le seuil configuré (999 kg).
- **Note :** Le calcul des jours restants nécessite un historique de consommation sur les 30 derniers jours. En environnement de test frais, cette information peut ne pas s'afficher si aucun mouvement de sortie n'a été enregistré précédemment.

3. Cliquez sur le bouton **"Créer DAs automatiques"** (icône éclair).
4. Le système crée automatiquement une DA pour chaque article sous le seuil.

**Attendu :** Un message de succès confirme la création des DAs automatiques.

5. Allez dans le menu **Achats** → **Demandes d'achat**.
6. Vérifiez qu'une nouvelle DA `AUTO-ALERT-FARINE` (ou similaire) est apparue avec statut `BROUILLON` ou `SOUMISE`.
7. Cette DA contient 500 kg de farine à commander.

---

## Scénario 3 — Consultation fournisseurs et bon de commande (BC)

### Étape 3.1 — Acheteur consulte les fournisseurs

1. Connectez-vous comme **Acheteur**.
2. Dans le menu **Achats**, cliquez **Demandes approuvées**.
3. Sélectionnez la DA pour les 3 souris + 10 clés USB (partie "À acheter").
4. Cliquez **Consulter fournisseurs**.
5. Pour chaque fournisseur disponible, saisissez les pro-forma :
   - Fournisseur A : souris 12 000 Ar, clé USB 15 000 Ar, délai 5 jours
   - Fournisseur B : souris 11 000 Ar, clé USB 14 000 Ar, délai 7 jours
   - Fournisseur C : souris 10 500 Ar, clé USB 13 500 Ar, délai 10 jours
6. Cliquez **Comparer les offres**.

**Attendu :** le comparateur affiche un tableau avec prix totaux, délais, et recommande le moins cher (Fournisseur B ou C selon pondération).

### Étape 3.2 — Choix du fournisseur et création du BC

1. Le système recommande **Fournisseur B** (meilleur équilibre prix/délai).
2. Sélectionnez Fournisseur B.
3. La DG peut ajuster les poids : augmentez le poids de l'urgence et choisissez **Fournisseur A** (délai plus court).
4. Cliquez **Générer le bon de commande**.
5. Vérifiez le BC PDF généré avec :
   - Référence BC
   - Lignes : 3 souris à 11 000 Ar, 10 clés USB à 14 000 Ar
   - Total HT, TVA 20%, TTC
6. Cliquez **Envoyer par email** (ou notez que l'email est simulé).

**Attendu :** le BC est créé avec statut `ENVOYE`, le pro-forma est lié au BC pour future facture, et le budget est engagé (173 000 Ar).

---

## Scénario 4 — Réception avec litiges (BL/BR, RAL, retour)

### Étape 4.1 — Réception conforme partielle

1. Connectez-vous comme **Magasinier** (ou l'acheteur selon configuration).
2. Dans le menu **Réception**, cliquez **Nouvelle réception**.
3. Sélectionnez le BC de Fournisseur A.
4. Saisissez la réception :
   - Souris : 3 reçues (conforme)
   - Clés USB : 10 reçues (conforme)
5. Cliquez **Valider le bon de livraison (BL)**.

**Attendu :** un BL est créé, le stock augmente de 3 souris et 10 clés USB. Le BR (bon de réception) est identique au BL car tout est conforme.

### Étape 4.2 — Réception avec litiges (farine)

1. Pour simuler un litige, connectez-vous comme **Acheteur**.
2. Créez un BC pour 500 kg de farine auprès de Minoterie A (suivez les étapes 3.1 à 3.2 avec prix 3 500 Ar/kg).
3. À la réception, saisissez :
   - Quantité livrée : `450` kg
   - Conforme : `430` kg
   - Défectueux : `20` kg
4. Pour les 20 kg défectueux, cochez **Créer un bon de retour**.
5. Motif : `TEST-COMPLET emballage abîmé`.
6. Cliquez **Valider la réception**.

**Attendu :**
- BL : 450 kg livrés
- BR : 430 kg acceptés en stock
- Bon de retour : 20 kg à retourner
- RAL (reste à livrer) : 50 kg (500 commandés - 450 livrés)

### Étape 4.3 — Bloquer le paiement sur le RAL

1. Vérifiez le BC de farine.
2. Le statut doit indiquer **Paiement bloqué** sur le RAL de 50 kg.
3. Le système ne doit pas permettre de payer la quantité non livrée.

**Attendu :** un blocage est posé dès la réception partielle. Le paiement ne pourra couvrir que les 430 kg acceptés.

---

## Scénario 5 — Facturation et 3-way match

### Étape 5.1 — Facture conforme

1. Connectez-vous comme **Comptable**.
2. Dans le menu **Facturation**, cliquez **Nouvelle facture**.
3. Sélectionnez le BC des souris/clés USB.
4. Saisissez la facture reçue :
   - Numéro : `FAC-TEST-001`
   - Date : date du jour
   - Montant HT : 173 000 Ar
   - TVA : 34 600 Ar
   - TTC : 207 600 Ar
5. Cliquez **Enregistrer la facture**.

**Attendu :** le 3-way match (BC/BL/Facture) est validé automatiquement car les quantités correspondent (3 souris, 10 clés). La facture passe en statut `A_PAYER`.

### Étape 5.2 — Facture avec excédent (farine)

1. Le fournisseur envoie une facture pour 500 kg de farine (au lieu de 430 kg acceptés).
2. Créez la facture :
   - Numéro : `FAC-TEST-002`
   - Quantité facturée : `500` kg
   - Montant TTC correspondant
3. Cliquez **Enregistrer**.

**Attendu :** **feux rouges** sur l'excédent de 70 kg (500 facturés - 430 reçus). La facture est bloquée avec un message d'exception motivée.

### Étape 5.3 — Paiement partiel

1. Sur la facture bloquée, cliquez **Paiement partiel**.
2. Saisissez le montant pour la partie acceptée : 430 kg × 3 500 Ar × 1.20 = 1 806 000 Ar.
3. Motif : `TEST-COMPLET paiement partiel conforme`.
4. Cliquez **Valider le paiement**.

**Attendu :** le paiement partiel est enregistré, la facture passe en `PARTIELLEMENT_PAYEE`. Les 70 kg restants ne seront payés qu'après réception et validation.

---

## Scénario 6 — Quarantaine et libération d'urgence

### Étape 6.1 — Produit livré par erreur en quarantaine

1. Le fournisseur livre du sucre roux au lieu de sucre blanc.
2. Connectez-vous comme **Magasinier**.
3. Dans **Quarantaine**, cliquez **Isoler un produit**.
4. Saisissez :
   - Article : **Sucre roux**
   - Dépôt source : **Magasin**
   - Quantité : `40` kg
   - Document / origine : `TEST-COMPLET livraison erronée`
   - Motif : `Produit non commandé`
5. Cliquez **Mettre en quarantaine**.

**Attendu :** la ligne est créée avec statut `EN_QUARANTAINE`. Le sucre roux est déplacé vers le dépôt Quarantaine. Il n'est dispo

nible pour aucune opération.

### Étape 6.2 — Libération d'urgence approuvée

1. La production a besoin du sucre roux en urgence.
2. Le magasinier ne peut pas libérer sa propre quarantaine.
3. Déconnectez-vous, connectez-vous comme **DG** (ou approbateur).
4. Dans **Quarantaine**, sélectionnez la ligne sucre roux.
5. Choisissez **Libérer vers un dépôt**, cible **Production**.
6. Motif : `TEST-COMPLET urgence production`.
7. Cliquez **Approuver la décision**.

**Attendu :** le statut passe à `LIBEREE`, le sucre roux est disponible en Production. La décision et les mouvements sont tracés dans le journal.

---

## Scénario 7 — Inventaire mobile et correction

### Étape 7.1 — Ouvrir un inventaire

1. Connectez-vous comme **Magasinier**.
2. Dans **Inventaires**, cliquez **Ouvrir un inventaire**.
3. Saisissez :
   - Référence : `INV-TEST-COMPLET-001`
   - Dépôt : **Magasin**
   - Type : **Total**
4. Cliquez **Ouvrir et figer le stock**.

**Attendu :** l'inventaire est créé avec statut `OUVERT`. Le stock est figé : aucun mouvement n'est possible sur le dépôt Magasin pendant l'inventaire.

### Étape 7.2 — Comptage mobile

1. Notez le théorique de farine (par exemple 430 kg après réception).
2. Dans une autre fenêtre, cliquez **Ouvrir comptage mobile**.
3. Scannez ou entrez le code-barres de la farine (`5901234123457`).
4. Saisissez une quantité comptée de `425` kg (écart -5 kg).
5. Motif : `TEST-COMPLET écart inventaire`.
6. Enregistrez le comptage.

**Attendu :** sur la page de l'inventaire, l'écart (-5 kg) et la progression s'affichent en temps réel.

### Étape 7.3 — Terminer et approuver

1. Comptez tous les autres articles du dépôt.
2. Cliquez **Terminer le comptage**.
3. Déconnectez-vous, connectez-vous comme **DG**.
4. Dans **Inventaires**, ouvrez `INV-TEST-COMPLET-001`.
5. Cliquez **Approuver les écarts**.
6. Motif : `TEST-COMPLET validation écarts`.
7. Cliquez **Clôturer l'inventaire**.

**Attendu :**
- Statuts : `OUVERT → COMPTE → RAPPROCHE → APPROUVE → CLOTURE`
- Un mouvement correctif de sortie de 5 kg est créé pour la farine
- Le stock est ajusté et les mouvements sont débloqués

---

## Scénario 8 — Vente, réservation, livraison, facture, encaissement

### Étape 8.1 — Créer un devis client

1. Connectez-vous comme **Commercial**.
2. Dans **Achats et stock**, cliquez **Devis clients**.
3. Dans **Créer un devis**, choisissez :
   - Client : **Boulangerie A**
   - Article : **Croissant**
   - Quantité : `20`
   - Prix unitaire : `1 500` Ar
4. Cliquez **Enregistrer le devis**.

**Attendu :** le devis est créé avec statut `BROUILLON`.

### Étape 8.2 — Accepter et réserver

1. Dans **Devis enregistrés**, trouvez le devis.
2. Cliquez **Accepter et réserver**.
3. Vérifiez la commande ouverte : quantité commandée `20`, réservée `20`.

**Attendu :** le stock de croissants : physique 100, réservé 20, disponible 80.

### Étape 8.3 — Livrer partiellement

1. Sur la fiche de commande, saisissez `15` dans **À livrer**.
2. Cliquez **Valider livraison**.
3. Vérifiez : livré 15, restant 5, réservé restant 5.

**Attendu :** physique passe à 85, réservé reste à 5.

### Étape 8.4 — Livrer le reste

1. Saisissez `5` et validez la seconde livraison.
2. Cliquez **Livraisons** dans le menu.

**Attendu :** la commande passe à `LIVREE`, physique 80, réservé 0. Deux livraisons sont visibles.

### Étape 8.5 — Facturer et encaisser

1. Dans **Ventes**, cliquez **Facturer la commande**.
2. La facture est générée automatiquement : 20 × 1 500 = 30 000 Ar HT.
3. Cliquez **Enregistrer la facture**.
4. Dans **Encaissements**, saisissez :
   - Mode de paiement : **Espèces**
   - Montant : `36 000` Ar (TTC)
5. Cliquez **Valider l'encaissement**.

**Attendu :** la facture passe en `SOLDEE`, l'encaissement est enregistré, la trésorerie est mise à jour.

---

## Scénario 9 — Fil d'Ariane (WOW transversal)

### Étape 9.1 — Visualiser la chaîne complète

1. Depuis n'importe quel document (DA, BC, facture, paiement), cliquez **Fil d'Ariane**.
2. Vérifiez que le graphe affiche toute la chaîne :
   - DA → pro-forma → BC → BL → BR → facture → paiement
   - Avec les mouvements de stock liés
   - Avec le journal d'audit

**Attendu :** un graphe interactif (Mermaid.js ou vis-network) montrant toutes les relations et permettant de naviguer entre les documents.

---

## Scénario 10 — Tableau de bord et KPI

### Étape 10.1 — Consulter le dashboard

1. Connectez-vous comme **DG**.
2. Cliquez **Tableau de bord** dans le menu.
3. Vérifiez les KPI affichés :

**KPI M1 (Demandes)**
- DA par statut (en attente, approuvées, servies par stock)
- Délai moyen de validation
- % DA servies par le stock

**KPI M2 (Achats)**
- Économie réalisée (prix retenu vs prix moyen)
- Nombre moyen d'offres par consultation

**KPI M3 (Réception)**
- Taux de livraison conforme par fournisseur
- RAL en cours
- Retards de livraison
- Réclamations

**KPI M4 (Finance)**
- Factures bloquées
- Montant à payer cette semaine
- Retards de paiement
- Encaissements attendus
- Trésorerie prévisionnelle

**KPI M5 (Stock/Ventes)**
- Valeur du stock (CUMP)
- Ruptures et articles sous seuil
- Valeur en quarantaine
- Écarts d'inventaire
- CA ventes

**KPI Budget**
- Budget par centre de coût : alloué / engagé / consommé

**Attendu :** tous les KPI sont calculés et affichés en lecture seule. Aucune modification n'est possible depuis le dashboard.

---

## Ce que ce parcours permet de conclure

Si chaque résultat attendu apparaît, vous avez vérifié le flux complet :
- **M1** : DA → approbation hiérarchique → dispatch stock
- **M2** : consultation fournisseurs → comparateur → BC
- **M3** : réception → BL/BR → litiges → RAL → bon de retour
- **M4** : facturation → 3-way match → blocage excédent → paiement partiel
- **M5** : quarantaine → inventaire → vente → réservation → livraison → encaissement
- **WOW** : fil d'Ariane → dashboard KPI

Les règles métier suivantes sont validées :
- Créateur ≠ approbateur (contrôle serveur)
- Stock consulté avant achat (non matière première)
- Matière première : achat ou production uniquement
- 3-way match avec tolérances
- Paiement différé du surplus
- Quarantaine disponible en urgence
- Mouvements tracés et audités
- Budget engagé à la création du BC
- Stock figé pendant inventaire

## Limites connues

- Les QR d'emplacements ne sont pas encore reliés aux lignes d'inventaire
- Le scan QR article ajoute un préfixe (utiliser code-barres EAN pour le comptage mobile)
- La DA automatique nécessite le port M1 connecté
- Les emails sont simulés si le service d'envoi n'est pas configuré
