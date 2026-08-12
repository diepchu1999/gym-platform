SELECT incident.id,
       incident.incident_code,
       incident.class_session_id,
       session.code AS session_code,
       incident.branch_id,
       incident.reason,
       incident.created_by_staff_id,
       incident.occurred_at
FROM groupclass.class_session_incident incident
JOIN groupclass.class_session session ON session.id = incident.class_session_id
WHERE incident.incident_code IN (:codes)
ORDER BY incident.occurred_at, incident.id
