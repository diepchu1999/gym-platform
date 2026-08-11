INSERT INTO rating.rating (
    subject_type,
    subject_id,
    author_member_id,
    booking_id,
    branch_id,
    rating,
    comment,
    author_visible_to_subject
)
VALUES (
    'PT',
    :trainerId,
    :authorMemberId,
    :bookingId,
    :branchId,
    :rating,
    :comment,
    :authorVisibleToSubject
)
RETURNING id,
          subject_id,
          author_member_id,
          booking_id,
          rating,
          comment,
          author_visible_to_subject,
          created_at
