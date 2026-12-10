DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'inventaire'
          AND column_name = 'reference'
    ) THEN
        ALTER TABLE inventaire ALTER COLUMN reference DROP NOT NULL;
    END IF;
END
$$;
