INSERT INTO groupclass.class_type (name, description)
VALUES (:name, :description)
RETURNING id, code
