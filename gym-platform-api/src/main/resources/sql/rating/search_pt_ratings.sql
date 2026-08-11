SELECT rating.id,
       rating.subject_id,
       rating.author_member_id,
       rating.booking_id,
       rating.rating,
       rating.comment,
       rating.author_visible_to_subject,
       rating.created_at,
       count(*) OVER () AS total_count
FROM rating.rating rating
WHERE rating.subject_type = 'PT'
  AND rating.branch_id = :branchId
  AND (:trainerId IS NULL OR rating.subject_id = :trainerId)
  AND (:rating IS NULL OR rating.rating = :rating)
  AND (:from IS NULL OR rating.created_at >= :from)
  AND (:to IS NULL OR rating.created_at <= :to)
ORDER BY rating.created_at DESC, rating.id DESC
LIMIT :size OFFSET :offset
