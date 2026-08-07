SELECT CAST(:memberId AS bigint) AS member_id,
       pg_advisory_xact_lock(
           hashtextextended('groupclass:trial:' || CAST(:memberId AS text), 0)
       ) AS acquired
