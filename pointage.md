
# Le projet RH a un site créé par migration : "IT University"
# Vérifie le nom réel avant de modifier le rayon.
PGPASSWORD=postgres psql -h localhost -U postgres -d rh -c "SELECT id, nom, rayon_metres, actif FROM site_travail;"

# Rayon large pour le test du pointage (5000 m)
PGPASSWORD=postgres psql -h localhost -U postgres -d rh -c "UPDATE site_travail SET rayon_metres = 5000 WHERE lower(nom) = lower('IT University');"

# Rayon réduit pour le test de proximité (100 m)
PGPASSWORD=postgres psql -h localhost -U postgres -d rh -c "UPDATE site_travail SET rayon_metres = 100 WHERE lower(nom) = lower('IT University');"