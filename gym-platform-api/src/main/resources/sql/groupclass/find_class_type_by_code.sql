SELECT id, code, name, description, created_at, updated_at
FROM groupclass.class_type
WHERE code = :code
