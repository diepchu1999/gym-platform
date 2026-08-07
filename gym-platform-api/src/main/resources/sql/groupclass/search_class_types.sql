SELECT
    id,
    code,
    name,
    description,
    created_at,
    updated_at,
    count(*) OVER() AS total_count
FROM groupclass.class_type
WHERE (:keyword IS NULL
       OR code ILIKE '%' || :keyword || '%'
       OR name ILIKE '%' || :keyword || '%')
ORDER BY name, code
LIMIT :size OFFSET :offset
