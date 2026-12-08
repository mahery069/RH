INSERT INTO site_travail (nom, latitude, longitude, rayon_metres, actif)
SELECT 'IT University', -18.98605000, 47.53272000, 100, true
WHERE NOT EXISTS (
    SELECT 1
    FROM site_travail
    WHERE lower(nom) = lower('IT University')
);
