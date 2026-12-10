# Rapport Final - Section 6 : Rôles et Droits

## 1. Gestion des Rôles dans le Système

### 1.1 Modèle de Rôle

Le système utilise une entité `Role` définie dans le package `mg.itu.rh.socle.model` avec les caractéristiques suivantes :

- **id** : Identifiant unique
- **code** : Code du rôle (ex: "CHEF_DEPARTEMENT", "ACHAT", "FINANCE", "DG")
- **libelle** : Libellé du rôle (ex: "Chef de Département", "Service Achat", "Direction Financière", "Directeur Général")

### 1.2 Rôles Définis

Les rôles principaux dans le système sont :

1. **DEMANDEUR**
   - Peut créer des demandes d'achat
   - Peut soumettre des demandes pour validation
   - Peut consulter ses propres demandes

2. **CHEF_DEPARTEMENT**
   - Peut valider les demandes de son département
   - Peut rejeter les demandes non conformes
   - Peut consulter les demandes du département

3. **ACHAT**
   - Peut valider les demandes après validation du chef
   - Peut créer des bons de commande
   - Peut gérer les fournisseurs
   - Peut envoyer les bons de commande aux fournisseurs

4. **FINANCE**
   - Peut valider les demandes après validation achat
   - Peut vérifier la disponibilité budgétaire
   - Peut valider les factures
   - Peut gérer les paiements

5. **DG (Directeur Général)**
   - Peut valider les demandes après validation finance
   - Peut approuver les budgets
   - A l'autorité finale sur les décisions

6. **MAGASINIER**
   - Peut créer des bons de réception
   - Peut valider les réceptions
   - Peut gérer le stock
   - Peut mettre en quarantaine des articles

7. **COMPTABLE**
   - Peut gérer les factures
   - Peut effectuer les rapprochements
   - Peut gérer les avoirs

### 1.3 Workflow de Validation par Rôle

Le système implémente un workflow d'approbation séquentiel basé sur les rôles :

```
DEMANDEUR → CHEF_DEPARTEMENT → ACHAT → FINANCE → DG
```

Chaque rôle a des droits spécifiques à chaque étape du workflow :

| Étape | Rôle Responsable | Action | Droit |
|-------|------------------|--------|-------|
| Création | DEMANDEUR | Créer DA | CREATE_DA |
| Soumission | DEMANDEUR | Soumettre DA | SUBMIT_DA |
| Validation 1 | CHEF_DEPARTEMENT | Valider/Rejeter | VALIDATE_DA_CHEF |
| Validation 2 | ACHAT | Valider/Rejeter | VALIDATE_DA_ACHAT |
| Validation 3 | FINANCE | Valider/Rejeter | VALIDATE_DA_FINANCE |
| Validation 4 | DG | Valider/Rejeter | VALIDATE_DA_DG |
| Création BC | ACHAT | Créer BC | CREATE_BC |
| Envoi BC | ACHAT | Envoyer BC | SEND_BC |
| Réception | MAGASINIER | Créer BR | CREATE_BR |
| Validation BR | MAGASINIER | Valider BR | VALIDATE_BR |
| Facturation | COMPTABLE | Créer Facture | CREATE_FACTURE |
| Validation Facture | FINANCE | Valider Facture | VALIDATE_FACTURE |
| Paiement | COMPTABLE | Marquer Payée | PAY_FACTURE |

## 2. Droits et Permissions

### 2.1 Matrice des Droits

| Fonctionnalité | DEMANDEUR | CHEF_DEPARTEMENT | ACHAT | FINANCE | DG | MAGASINIER | COMPTABLE |
|----------------|-----------|-------------------|-------|---------|-----|------------|-----------|
| Créer DA | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Soumettre DA | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Valider DA (Chef) | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Valider DA (Achat) | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ |
| Valider DA (Finance) | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ |
| Valider DA (DG) | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ |
| Créer BC | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ |
| Envoyer BC | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ |
| Accepter BC | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ |
| Créer BR | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ |
| Valider BR | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ |
| Créer Facture | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ |
| Valider Facture | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ |
| Payer Facture | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ |
| Gérer Stock | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ |
| Quarantaine | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ |
| Rapprochement | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ |

### 2.2 Implémentation des Droits

Les droits sont implémentés à plusieurs niveaux :

1. **Niveau Service** : Les services vérifient les droits avant d'exécuter les actions
2. **Niveau Controller** : Les controllers filtrent les accès aux endpoints
3. **Niveau Vue** : Les templates Thymeleaf affichent ou masquent les boutons selon les droits

## 3. Sécurité et Authentification

### 3.1 Authentification

Le système utilise Spring Security pour l'authentification des utilisateurs. Chaque utilisateur est associé à un ou plusieurs rôles.

### 3.2 Autorisation

L'autorisation est basée sur les rôles et les permissions. Les annotations Spring Security sont utilisées pour sécuriser les endpoints sensibles.

### 3.3 Audit

Toutes les actions sensibles sont tracées avec :
- L'utilisateur qui a effectué l'action
- La date et l'heure de l'action
- Le type d'action effectuée
- Les données modifiées

## 4. Gestion des Centres de Coût

### 4.1 Hiérarchie des Centres de Coût

Les centres de coût sont organisés de manière hiérarchique :
- Un centre de coût peut avoir un centre parent
- Les budgets sont alloués par centre de coût et par année
- Les demandes d'achat sont rattachées à un centre de coût

### 4.2 Droits par Centre de Coût

Les rôles peuvent avoir des droits limités à certains centres de coût :
- Un chef de département ne valide que les demandes de son département
- Le DG peut valider toutes les demandes

## 5. Conclusion

Le système de gestion des rôles et droits permet :
- Une séparation claire des responsabilités
- Un contrôle d'accès granulaire
- Une traçabilité complète des actions
- Une flexibilité pour l'évolution des droits

L'implémentation respecte les principes de sécurité et facilite l'administration des utilisateurs et de leurs permissions.
