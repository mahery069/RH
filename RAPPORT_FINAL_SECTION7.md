# Rapport Final - Section 7 : Effets WOW et Architecture Technique

## 1. Effets WOW (Fonctionnalités Impressionnantes)

Les "Effets WOW" sont des fonctionnalités avancées qui apportent une valeur ajoutée significative et impressionnent les utilisateurs par leur innovation et leur utilité pratique.

### 1.1 WOW 1 : Approbation par Email

**Description** : Permettre aux validateurs d'approuver ou rejeter les demandes directement depuis leur email, sans se connecter à l'application.

**Avantages** :
- Gain de temps pour les décideurs
- Réduction du délai de validation
- Amélioration de l'expérience utilisateur
- Traçabilité des réponses par email

**Implémentation technique** :
- Intégration d'un serveur de messagerie (SMTP/IMAP)
- Génération de liens d'action sécurisés avec tokens
- Traitement asynchrone des réponses email
- Notification automatique aux demandeurs

### 1.2 WOW 2 : Comparateur Fournisseurs Multi-Critères

**Description** : Outil de comparaison intelligent des fournisseurs basé sur plusieurs critères (prix, délai, qualité, fiabilité).

**Avantages** :
- Aide à la décision pour les acheteurs
- Optimisation des coûts
- Historique des performances fournisseurs
- Scoring automatique

**Implémentation technique** :
- Algorithme de scoring pondéré
- Base de données historique des fournisseurs
- Interface visuelle de comparaison
- Export des résultats

### 1.3 WOW 3 : Photos et Signature Réception Mobile

**Description** : Application mobile permettant de prendre des photos des marchandises reçues et d'apposer une signature numérique lors de la réception.

**Avantages** :
- Preuve visuelle de l'état des marchandises
- Signature numérique juridiquement valide
- Gain de temps pour les réceptionnaires
- Réduction des litiges

**Implémentation technique** :
- Application mobile (Android/iOS ou PWA)
- Intégration caméra et signature tactile
- Synchronisation avec le système central
- Stockage sécurisé des images

### 1.4 WOW 4 : Feux Rouges sur Écarts Facture

**Description** : Système d'alerte automatique qui détecte les écarts entre BC, BR et facture et bloque le paiement en cas d'incohérence.

**Avantages** :
- Prévention des erreurs de paiement
- Détection des fraudes
- Automatisation du contrôle qualité
- Réduction des pertes financières

**Implémentation technique** :
- Algorithme de rapprochement automatique
- Règles de validation configurables
- Interface de gestion des alertes
- Workflow de déblocage

### 1.5 WOW 5 : Inventaire Mobile et Alertes Stock

**Description** : Application mobile pour réaliser des inventaires sur place avec alertes en temps réel sur les ruptures de stock.

**Avantages** :
- Inventaires plus rapides et précis
- Alertes proactives sur les stocks bas
- Gestion des réservations
- Historique des mouvements

**Implémentation technique** :
- Scan de codes-barres/QR codes
- Synchronisation offline/online
- Notifications push
- Tableaux de bord en temps réel

## 2. Architecture Technique

### 2.1 Architecture Globale

Le système suit une architecture en couches typique des applications Spring Boot :

```
┌─────────────────────────────────────────────────────────┐
│                    Présentation                        │
│  (Controllers Thymeleaf + REST API)                   │
└─────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────┐
│                      Business Layer                     │
│  (Services avec logique métier)                        │
└─────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────┐
│                   Data Access Layer                    │
│  (Repositories JPA)                                     │
└─────────────────────────────────────────────────────────┘
                            ↓
┌─────────────────────────────────────────────────────────┐
│                      Database                           │
│  (PostgreSQL/MySQL)                                     │
└─────────────────────────────────────────────────────────┘
```

### 2.2 Stack Technique

| Couche | Technologie | Version |
|--------|-------------|---------|
| Backend | Java | 21 |
| Framework | Spring Boot | 3.x |
| ORM | Hibernate/JPA | Dernière |
| Template Engine | Thymeleaf | 3.x |
| Build Tool | Maven | 3.x |
| Database | PostgreSQL/MySQL | Dernière |
| Testing | JUnit 5 + Mockito | Dernière |
| Security | Spring Security | 6.x |

### 2.3 Structure des Packages

```
mg.itu.rh
├── socle              # Module socle (rôles, budget, numérotation)
│   ├── model
│   ├── repository
│   └── service
├── besoin             # Module besoin (départements)
│   ├── model
│   ├── repository
│   └── service
├── contrat            # Module contrat (employés)
│   ├── model
│   ├── repository
│   └── service
├── achat              # Module achat (DA, BC, BR, Facture)
│   ├── model
│   ├── repository
│   ├── service
│   └── web
├── stock              # Module stock (articles, mouvements)
│   ├── model
│   ├── repository
│   └── service
├── dossier            # Module dossier (fournisseurs)
│   ├── model
│   └── repository
└── commun             # Classes communes
    └── AuditableEntity
```

### 2.4 Patterns de Conception Utilisés

1. **Repository Pattern** : Abstraction de l'accès aux données
2. **Service Layer Pattern** : Encapsulation de la logique métier
3. **DTO Pattern** : Transfert de données entre couches
4. **Builder Pattern** : Construction d'objets complexes
5. **Strategy Pattern** : Algorithmes interchangeables (validation)

### 2.5 Gestion des Transactions

Les transactions sont gérées via l'annotation `@Transactional` de Spring :
- Propagation REQUIRED par défaut
- Rollback automatique en cas d'exception
- Isolation READ_COMMITTED

### 2.6 Sécurité

1. **Authentication** : Spring Security avec JWT
2. **Authorization** : RBAC (Role-Based Access Control)
3. **CSRF Protection** : Activée pour les formulaires
4. **Password Encryption** : BCrypt

### 2.7 Performance

1. **Lazy Loading** : Chargement différé des relations JPA
2. **Caching** : Cache de deuxième niveau Hibernate
3. **Indexation** : Index sur les clés étrangères et champs de recherche
4. **Pagination** : Pour les listes volumineuses

### 2.8 Tests

1. **Tests Unitaires** : JUnit 5 + Mockito
2. **Tests d'Intégration** : Spring Boot Test
3. **Tests End-to-End** : Selenium (optionnel)
4. **Couverture de Code** : JaCoCo

## 3. Scalabilité et Évolutivité

### 3.1 Scalabilité Horizontale

L'architecture permet :
- Déploiement sur plusieurs instances
- Load balancing via Nginx/Apache
- Session stateless (JWT)
- Base de données partagée

### 3.2 Évolutivité

Le système modulaire facilite :
- Ajout de nouveaux modules fonctionnels
- Extension des workflows existants
- Intégration de nouveaux services externes
- Adaptation aux nouveaux besoins métier

## 4. Déploiement

### 4.1 Environnements

- **Dev** : Environnement de développement local
- **Test** : Environnement de tests d'intégration
- **Preprod** : Environnement production
- **Prod** : Environnement de production

### 4.2 CI/CD

Pipeline recommandé :
1. Build Maven
2. Tests unitaires
3. Tests d'intégration
4. Analyse de code (SonarQube)
5. Build Docker image
6. Déploiement sur Kubernetes/Docker Compose

## 5. Monitoring et Logging

### 5.1 Logging

- SLF4J + Logback
- Niveaux : DEBUG, INFO, WARN, ERROR
- Logs structurés (JSON)
- Centralisation via ELK Stack

### 5.2 Monitoring

- Metrics via Spring Boot Actuator
- Prometheus + Grafana
- Alertes sur les incidents
- Health checks

## 6. Conclusion

L'architecture technique du système RH est moderne, robuste et évolutive. Elle respecte les meilleures pratiques du développement logiciel et facilite l'ajout des fonctionnalités WOW qui apporteront une valeur ajoutée significative aux utilisateurs.

La séparation claire des responsabilités, l'utilisation de patterns éprouvés et l'adoption de technologies standards garantissent la maintenabilité et la pérennité du système.



ALTER TABLE bon_commande DROP CONSTRAINT IF EXISTS bon_commande_statut_check;

ALTER TABLE bon_commande DROP CONSTRAINT IF EXISTS bon_commande_statut_check;
ALTER TABLE ligne_bon_commande DROP CONSTRAINT IF EXISTS ligne_bon_commande_statut_check;
SELECT conname FROM pg_constraint WHERE conrelid = 'document'::regclass AND contype = 'c';
-- puis DROP la contrainte trouvée sur document.type_document (valeurs TypeDocument)
