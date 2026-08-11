# Rating

## P8.B Scope

The `rating` module owns one source of truth, `rating.rating`, for every rating
subject. P8.B implements the PT vertical first; CLASS/BRANCH/SERVICE/EQUIPMENT/
SUPPORT remain schema placeholders without submission flows.

## PT Rating Eligibility

- Scores range from 1 to 5.
- The booking must be PT, `COMPLETED`, have `completed_by_trainer_at`, and belong
  to the exact member and trainer. Rating verifies this through `pt.api`; it does
  not read the `pt` or `booking` schema.
- Each PT booking can be rated once; partial unique index
  `ux_rating_pt_booking_once` is the race authority.
- The author is always hidden from the trainer. Constraint
  `ck_rating_pt_author_hidden` and the privacy-by-default false value enforce it.
- There is no HTTP submission endpoint. `rating.api.RatingSubmission` waits for
  member authentication; staff cannot enter feedback on behalf of a member.

## Reads And Permissions

- `GET /api/v1/admin/ratings/pt` requires `RATING_VIEW`, returns score/content,
  and never calls `member.api`.
- `GET /api/v1/admin/ratings/pt/with-authors` additionally requires
  `RATING_VIEW_AUTHOR`, batch-resolves members through `member.api`, and writes
  `RATING_AUTHORS_VIEWED` audit data in the same transaction.
- Every query requires `branchCode`; rating snapshots `branch_id` to enforce
  scope without cross-schema joins.
- A trainer sees only ratings for their own trainer profile. Class instructors
  cannot use the PT endpoint while CLASS ratings are not implemented. Managers
  and customer care may view scores within their branch; author identity remains
  restricted to the manager roles that already hold `RATING_VIEW_AUTHOR`.

## Smoke Test

Because member authentication is not available, a local fixture creates one
completed PT booking and inserts a rating directly. It is not a business API and
must not be used in UAT/production. The default read must omit `author`; the
sensitive read includes it and creates an audit entry.
