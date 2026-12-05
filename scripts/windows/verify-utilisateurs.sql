WITH target AS (
    SELECT to_regclass('utilisateurs') AS oid
), expected_column(name, data_type, required, identity_column) AS (
    VALUES
        ('id', 'bigint', true, true),
        ('username', 'character varying(100)', true, false),
        ('password_hash', 'character varying(255)', true, false),
        ('role', 'character varying(20)', true, false),
        ('actif', 'boolean', true, false),
        ('etudiant_id', 'bigint', false, false),
        ('enseignant_id', 'bigint', false, false)
), expected_constraint(name, kind, referenced_table) AS (
    VALUES
        ('id', 'p', NULL),
        ('username', 'u', NULL),
        ('etudiant_id', 'u', NULL),
        ('enseignant_id', 'u', NULL),
        ('etudiant_id', 'f', 'etudiants'),
        ('enseignant_id', 'f', 'enseignants')
)
SELECT target.oid IS NOT NULL
    AND NOT EXISTS (
        SELECT 1 FROM expected_column expected
        WHERE NOT EXISTS (
            SELECT 1 FROM pg_attribute a
            WHERE a.attrelid = target.oid AND a.attname = expected.name AND NOT a.attisdropped
              AND format_type(a.atttypid, a.atttypmod) = expected.data_type
              AND a.attnotnull = expected.required
              AND (a.attidentity <> '') = expected.identity_column
        )
    )
    AND NOT EXISTS (
        SELECT 1 FROM expected_constraint expected
        WHERE NOT EXISTS (
            SELECT 1 FROM pg_constraint c
            JOIN pg_attribute a ON a.attrelid = c.conrelid AND c.conkey = ARRAY[a.attnum]
            WHERE c.conrelid = target.oid AND c.contype::text = expected.kind
              AND a.attname = expected.name AND c.convalidated
              AND (expected.referenced_table IS NULL OR c.confrelid = to_regclass(expected.referenced_table))
        )
    )
    AND EXISTS (
        SELECT 1 FROM pg_constraint c
        JOIN pg_attribute a ON a.attrelid = c.conrelid AND c.conkey = ARRAY[a.attnum]
        WHERE c.conrelid = target.oid AND c.contype = 'c' AND a.attname = 'role' AND c.convalidated
          AND pg_get_constraintdef(c.oid) LIKE ALL (ARRAY['%''ADMIN''%', '%''ENSEIGNANT''%', '%''ETUDIANT''%'])
    )
FROM target;
