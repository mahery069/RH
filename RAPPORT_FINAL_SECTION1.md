# Rapport Final - Section 1 : Contexte, Objectifs et Principes

## 1. Contexte du Projet

Le projet RH vise à développer une application de gestion des ressources humaines complète pour l'entreprise. L'objectif est de digitaliser et automatiser les processus RH, notamment la gestion des demandes d'achat, des approbations, des commandes fournisseurs, des réceptions, des factures et du stock.

### 1.1 Environnement Technique

- **Framework** : Spring Boot 3.x avec Java 21
- **Base de données** : JPA/Hibernate
- **Interface utilisateur** : Thymeleaf pour les vues web
- **Architecture** : Architecture en couches (Controller → Service → Repository)
- **Gestion de dépendances** : Maven

### 1.2 Modules Principaux

Le système est organisé en plusieurs modules fonctionnels :

- **Socle** : Gestion des rôles, centres de coût, budgets, numérotation
- **Besoin** : Gestion des départements et des besoins
- **Contrat** : Gestion des employés et contrats
- **Achat** : Gestion du cycle d'achat complet (DA → BC → BR → Facture)
- **Stock** : Gestion des articles et mouvements de stock
- **Dossier** : Gestion des fournisseurs

## 2. Objectifs du Projet

### 2.1 Objectifs Fonctionnels

1. **Gestion des Demandes d'Achat (DA)**
   - Création de demandes avec lignes d'articles
   - Workflow de validation multi-étapes (Chef → Achat → Finance → DG)
   - Suivi de l'état des demandes en temps réel

2. **Gestion des Bon de Commande (BC)**
   - Création de BC à partir de DA validées
   - Sélection des fournisseurs
   - Envoi, acceptation, rejet et annulation des BC
   - Suivi des livraisons (partielle/total)

3. **Gestion des Bons de Réception (BR)**
   - Création de BR à partir de BC acceptés
   - Validation des quantités reçues
   - Gestion des articles conformes/défectueux
   - Mise à jour automatique du stock

4. **Gestion des Factures**
   - Création de factures à partir de BR
   - Validation et paiement des factures
   - Rapprochement avec BC et BR

5. **Gestion du Stock**
   - Suivi des entrées/sorties
   - Gestion de la quarantaine
   - Libération d'urgence
   - Inventaire avec mouvements correctifs

6. **Gestion des Retours**
   - Création de bons de retour
   - Gestion des avoirs fournisseurs

### 2.2 Objectifs Techniques

1. **Architecture modulaire et extensible**
2. **Séparation des responsabilités (Controller/Service/Repository)**
3. **Gestion transactionnelle des opérations**
4. **Tests unitaires pour les services critiques**
5. **Interface utilisateur intuitive avec Thymeleaf**

## 3. Principes de Conception

### 3.1 Principes SOLID

- **Single Responsibility** : Chaque classe a une responsabilité unique
- **Open/Closed** : Les classes sont ouvertes à l'extension mais fermées à la modification
- **Liskov Substitution** : Les sous-classes peuvent remplacer leurs classes parentes
- **Interface Segregation** : Les interfaces sont spécifiques et non surchargées
- **Dependency Inversion** : Dépendance des abstractions plutôt que des implémentations concrètes

### 3.2 Principes de Gestion

1. **Workflow d'approbation**
   - Les demandes d'achat doivent être validées par plusieurs niveaux hiérarchiques
   - Chaque étape de validation est traçable avec date et validateur

2. **Traçabilité**
   - Chaque document (DA, BC, BR, Facture) a une référence unique
   - Les liens entre documents sont maintenus (BC ↔ DA, BR ↔ BC, Facture ↔ BR)

3. **Intégrité des données**
   - Les transactions assurent la cohérence des données
   - Les contraintes de base de données garantissent l'intégrité référentielle

4. **Gestion du stock**
   - Le stock est mis à jour automatiquement lors des réceptions
   - La quarantaine permet d'isoler les articles en attente de validation
   - Les mouvements de stock sont tous tracés

### 3.3 Principes UX

1. **Interface claire et intuitive**
2. **Feedback utilisateur immédiat (messages de succès/erreur)**
3. **Actions contextuelles selon l'état des documents**
4. **Navigation fluide entre les documents liés**

## 4. Réalisations

### 4.1 Phase 1 - Socle : Extension RH
- Création des entités : CentreCout, Budget, SequenceNumerotation
- Services : BudgetService, SequenceNumerotationService
- Repositories correspondants
- Initialisation des données de test

### 4.2 Phase 2 - Flux Principal

**DA + Validation**
- DemandeAchatService avec workflow de validation
- DemandeAchatController avec vues Thymeleaf
- Templates : liste, formulaire, détail

**Consultation + BC**
- BonCommandeService avec cycle de vie complet
- BonCommandeController avec vues
- Templates : liste, détail

**Réception (BL, BR)**
- BonReceptionService avec gestion des conformités
- BonReceptionController avec vues
- Templates : liste, détail

**Facturation + Paiement**
- FactureService avec validation et paiement
- FactureFournisseurController avec vues
- Templates : liste, détail

**Stock + Ventes**
- StockService avec mise à jour automatique
- Intégration avec les BR

### 4.3 Phase 3 - Intégration

**Rapprochement 3 pièces**
- RapprochementService pour vérifier la cohérence BC/BR/Facture

**Retours / Avoirs**
- BonRetourService pour gérer les retours fournisseurs

**Quarantaine et libération d'urgence**
- QuarantaineService pour isoler et libérer les articles

**Inventaire**
- InventaireService pour les mouvements correctifs et le suivi

**Scénario de démonstration**
- DemoWorkflowService pour le scénario bout en bout

### 4.4 Phase 4 - Tests

**Tests unitaires**
- DemandeAchatServiceTest avec 13 tests (tous passés)

## 5. Conclusion

Le projet a permis de mettre en place un système complet de gestion des achats et du stock, respectant les principes de conception SOLID et offrant une expérience utilisateur fluide. L'architecture modulaire facilite l'extension future du système avec de nouvelles fonctionnalités.
