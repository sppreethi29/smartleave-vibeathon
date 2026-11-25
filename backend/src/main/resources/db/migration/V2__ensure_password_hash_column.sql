SET @smartleave_password_hash_migration = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE employees ADD COLUMN password_hash VARCHAR(100) NULL',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'employees'
      AND column_name = 'password_hash'
);

PREPARE smartleave_password_hash_statement FROM @smartleave_password_hash_migration;
EXECUTE smartleave_password_hash_statement;
DEALLOCATE PREPARE smartleave_password_hash_statement;
