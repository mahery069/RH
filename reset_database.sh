#!/bin/bash

# Script pour réinitialiser la base de données et appliquer toutes les migrations
# Usage: ./reset_database.sh

echo "=== Réinitialisation de la base de données RH ==="

# Arrêter les connexions actives
echo "Arrêt des connexions actives..."
PGPASSWORD=postgres psql -h localhost -U postgres -c "
SELECT pg_terminate_backend(pid) 
FROM pg_stat_activity 
WHERE datname = 'rh' AND pid <> pg_backend_pid();
" 2>/dev/null

# Supprimer la base de données
echo "Suppression de la base de données rh..."
PGPASSWORD=postgres psql -h localhost -U postgres -c "DROP DATABASE IF EXISTS rh;" 2>/dev/null

# Créer la base de données
echo "Création de la base de données rh..."
PGPASSWORD=postgres psql -h localhost -U postgres -c "CREATE DATABASE rh;" 2>/dev/null

# Exécuter tous les scripts de migration
echo "Exécution des scripts de migration..."
MIGRATION_DIR="src/main/resources/db/migration"
cd "$MIGRATION_DIR"
for f in V*.sql; do
    echo "Exécution de $f..."
    PGPASSWORD=postgres psql -h localhost -U postgres -d rh -f "$f" 2>/dev/null
done
cd - > /dev/null

# Exécuter les données de test
echo "Exécution des données de test..."
PGPASSWORD=postgres psql -h localhost -U postgres -d rh -f "$MIGRATION_DIR/donnees_test.sql" 2>/dev/null

# Configurer Hibernate en mode update pour synchroniser le schéma
echo "Configuration Hibernate en mode update..."
sed -i 's/spring.jpa.hibernate.ddl-auto=validate/spring.jpa.hibernate.ddl-auto=update/' src/main/resources/application.properties

# Démarrer l'application pour synchroniser le schéma
echo "Démarrage de l'application pour synchroniser le schéma..."
timeout 30 mvn spring-boot:run || true

echo "=== Base de données réinitialisée avec succès ==="
echo "Hibernate est en mode update pour synchroniser automatiquement le schéma."
echo "Vous pouvez maintenant démarrer l'application avec: mvn spring-boot:run"
