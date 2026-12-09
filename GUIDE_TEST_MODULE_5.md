# Test manuel simple — Module 5 « Achats et stock »

Ce guide suit le parcours prévu par le TODO M5, dans l'ordre. À chaque étape,
regardez le résultat affiché avant de continuer. Utilisez `http://localhost:8080`
comme adresse de base.

## Avant de commencer

1. Démarrez l'application.
2. Si les données M5 ne sont pas encore chargées, exécutez depuis la racine du
   projet :

   ```bash
   PGPASSWORD=postgres psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d rh \
     -f src/main/resources/db/migration/seed_m5_test.sql
   ```

3. Ouvrez <http://localhost:8080/login>.

Comptes du jeu de test — mot de passe commun : **`Passw0rd!`**

| Quand le guide dit de se connecter comme… | Login |
|---|---|
| Magasinier | `magasinier-m5` |
| Approbateur | `approbateur-m5` |
| Commercial | `commercial-m5` |
| Acheteur | `acheteur-m5` |

Données principales déjà chargées : farine T55 (`FAR001`, 200 kg), sucre blanc
(`SUC001`, 120 kg), sucre roux (`SUC002`, 40 kg en quarantaine), beurre
(`BEU001`, 50 kg), croissants (`CRO001`, 100 pièces), dépôts Magasin,
Production et Quarantaine, client Boulangerie A.

## Parcours à faire

### Étape 1 — Vérifier les articles, dépôts et le stock

1. Connectez-vous comme **Magasinier**.
2. Dans le menu **Achats et stock**, cliquez **Articles et dépôts**.
3. Vérifiez que vous voyez les cinq articles, les trois dépôts et les quantités
   initiales listés ci-dessus.
4. Sur la ligne **Farine T55**, cliquez **Fiche stock**.
5. Vérifiez :
   - physique : **200 kg** ;
   - réservé : **0 kg** ;
   - disponible : **200 kg** ;
   - CUMP : **3 500 Ar/kg** ;
   - lots `LOT001` avant `LOT002` selon leur date de péremption.
6. Cliquez sur l'étiquette QR d'un article et vérifiez qu'un PDF s'ouvre.

**Si ces valeurs ne correspondent pas :** arrêtez le test et rechargez le seed
M5 avant de poursuivre.

### Étape 2 — Tester une sortie et un transfert

1. Dans le menu, cliquez **Mouvements**.
2. Dans **Enregistrer une opération**, choisissez :
   - Article : **Farine T55** ;
   - Dépôt : **Magasin** ;
   - Opération : **Sortie vers un service** ;
   - Quantité : `5` ;
   - Motif / référence : `TEST-M5 sortie service`.
3. Cliquez **Enregistrer le mouvement**.
4. Retournez dans **Vue du stock**, puis ouvrez la fiche farine.

**Attendu :** le stock physique et disponible du magasin sont passés de 200 à
**195 kg**. L'historique montre une sortie de 5 kg avec son document.

5. Revenez dans **Mouvements**, dans le formulaire **Transférer entre dépôts**,
   sélectionnez :
   - Article : **Farine T55** ;
   - Source : **Magasin** ;
   - Destination : **Production** ;
   - Quantité : `10` ;
   - Motif : `TEST-M5 transfert`.
6. Cliquez **Valider le transfert**.
7. Vérifiez la fiche stock par dépôt.

**Attendu :** magasin = **185 kg**, production = **10 kg**. Le total reste
**195 kg** et l'historique présente une sortie et une entrée de transfert.

8. Sur **Mouvements**, essayez une sortie de **999999 kg** avec un motif.

**Attendu :** l'application refuse la sortie pour stock insuffisant ; aucun
mouvement correspondant ne doit apparaître dans l'historique.

### Étape 3 — Mettre en quarantaine, puis décider avec un autre compte

1. Connecté comme **Magasinier**, cliquez **Quarantaine**.
2. Dans **Isoler un produit**, saisissez :
   - Article : **Sucre blanc** ;
   - Dépôt source : **Magasin** ;
   - Quantité : `5` ;
   - Document / origine : `TEST-M5 contrôle qualité` ;
   - Motif : `Emballage endommagé`.
3. Cliquez **Mettre en quarantaine**.
4. Regardez la ligne créée. Ouvrez **Vue du stock** et consultez le sucre blanc.

**Attendu :** la ligne est `EN_QUARANTAINE`, la quantité disponible baisse de
5 kg et le physique total tient compte du déplacement vers le dépôt quarantaine.

5. Essayez de décider cette ligne avec le compte magasinier : libération vers
   **Magasin**, motif `TEST-M5 décision`.

**Attendu :** l'opération est refusée car le demandeur ne peut pas approuver sa
propre demande.

6. Déconnectez-vous. Connectez-vous comme **Approbateur**, retournez dans
   **Quarantaine**, choisissez **Libérer vers un dépôt**, cible **Magasin**,
   motif `TEST-M5 libération approuvée`, puis cliquez **Approuver la décision**.

**Attendu :** le statut devient `LIBEREE` et la quantité est de nouveau
disponible au magasin. La décision et les mouvements sont visibles.

### Étape 4 — Ajustement nécessitant une approbation

1. Déconnectez l'approbateur et reconnectez-vous comme **Magasinier**.
2. Ouvrez **Mouvements**.
3. Saisissez un **Ajustement motivé** sur la farine du magasin :
   - sens : **Entrée** ;
   - quantité : `100` ;
   - coût unitaire : `3500` ;
   - motif : `TEST-M5 ajustement à approuver`.
4. Cliquez **Enregistrer le mouvement**.

**Attendu :** le message indique une soumission à approbation ; le stock ne
change pas encore.

5. Déconnectez-vous, connectez-vous comme **Approbateur**, puis ouvrez
   **Mouvements**.
6. Dans **Ajustements et rebuts à approuver**, vérifiez la ligne, choisissez
   **Approuver**, tapez `TEST-M5 vérification` dans le motif et cliquez
   **Confirmer**.
7. Consultez la fiche stock de la farine.

**Attendu :** l'opération est exécutée seulement après approbation et le stock
augmente de 100 kg. L'approbateur doit être différent du demandeur.

### Étape 5 — Faire un inventaire et vérifier le comptage live

1. Connectez-vous comme **Magasinier** et cliquez **Inventaires**.
2. Dans **Ouvrir un inventaire**, saisissez :
   - Référence : `INV-TEST-M5-001` ;
   - Dépôt : **Production** ;
   - Type : **Total**.
3. Cliquez **Ouvrir et figer le stock**.
4. Notez le théorique de farine (**10 kg**, après le transfert de l'étape 2).
5. Dans une autre fenêtre ou sur un téléphone, cliquez **Ouvrir comptage
   mobile**.
6. Scannez le code-barres de la farine si la caméra est disponible ; sinon
   entrez son code-barres `5901234123457`, cliquez **Rechercher**, puis saisissez
   une quantité comptée de `9` et le motif `TEST-M5 écart inventaire`.
7. Enregistrez le comptage. Sur la fenêtre responsable, vérifiez l'écart et la
   progression qui se mettent à jour.
8. Comptez les autres articles affichés dans la liste mobile pour finir toutes
   les lignes.
9. Sur la page de l'inventaire, cliquez **Terminer le comptage**.
10. Déconnectez-vous et connectez-vous comme **Approbateur**. Retournez dans
    **Inventaires**, ouvrez `INV-TEST-M5-001`, puis cliquez **Approuver les
    écarts**.
11. Après approbation, cliquez **Clôturer l'inventaire**.

**Attendu :** l'écart farine est `-1 kg`, valorisé avec le CUMP. L'approbation
crée un mouvement correctif de sortie d'un kilo. Les statuts suivent
`OUVERT → COMPTE → RAPPROCHE → APPROUVE → CLOTURE`. Les mouvements du dépôt sont
bloqués pendant l'inventaire.

**Limite QR connue :** le parcours mobile par code-barres EAN et saisie manuelle
est à tester. Les QR d'article ajoutent un préfixe et les QR d'emplacements ne
sont pas encore reliés aux lignes d'inventaire ; ne considérez pas ces deux
scans QR comme validés.

### Étape 6 — Vérifier devis, réservation puis livraison

1. Déconnectez-vous et connectez-vous comme **Commercial**.
2. Dans le menu **Achats et stock**, cliquez **Devis clients**.
3. Dans **Créer un devis**, choisissez **Boulangerie A**, article **Croissant**,
   quantité `10`, prix unitaire `1500`.
4. Cliquez **Enregistrer le devis**.
5. Dans **Devis enregistrés**, trouvez le devis et cliquez **Accepter et
   réserver**.
6. Sur la commande ouverte, vérifiez la quantité commandée et réservée :
   **10 croissants**.
7. Dans le menu, ouvrez **Vue du stock** et consultez le croissant.

**Attendu :** physique reste à 100, réservé passe à 10, disponible passe à 90.

8. Revenez à la fiche de commande. Saisissez `4` dans **À livrer**, puis cliquez
   **Valider livraison**.
9. Vérifiez : livré `4`, restant à livrer `6`, réservé restant `6`.
10. Saisissez `6` et validez la seconde livraison.
11. Cliquez **Livraisons** dans le menu.

**Attendu :** deux livraisons sont visibles, la commande passe à `LIVREE`,
   physique passe à 90 et la réservation restante à 0. Essayer de livrer plus
   que le restant commandé doit être refusé.

### Étape 7 — Vérifier les alertes et le réapprovisionnement

1. Ouvrez **Articles et dépôts**, puis modifiez l'article farine.
2. Mettez son stock minimum à `999` et enregistrez.
3. Dans le menu, cliquez **Alertes de rupture**.

**Attendu :** la farine apparaît **Sous le seuil** avec disponible, seuil,
consommation moyenne et estimation des jours restants.

La création automatique d'une demande d'achat nécessite la connexion effective
au service M1. En M5 seul, vérifiez l'affichage de l'alerte ; n'attendez pas
qu'une DA soit créée si le port M1 n'est pas installé.

## Ce que ce parcours permet de conclure

Si chaque résultat attendu apparaît, vous avez vérifié le parcours M5 principal :
articles/dépôts → stock → mouvements/transfert → quarantaine et approbation →
inventaire/correction → devis/réservation/livraison → alerte.

La réception fournisseur via M3, la quantité « commandée » provenant de M2,
ainsi que la facture et l'encaissement M4 ne sont pas des étapes autonomes du
test M5.
