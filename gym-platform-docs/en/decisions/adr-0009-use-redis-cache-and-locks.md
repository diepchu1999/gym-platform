# ADR-0009: Use Redis for Cache and Short-Lived Locks

> English version. Vietnamese (canonical): [`../../vi/decisions/adr-0009-use-redis-cache-and-locks.md`](../../vi/decisions/adr-0009-use-redis-cache-and-locks.md).

## Status
Proposed

## Context
QR check-in needs a short-lived, one-time token (TTL 30–60s), duplicate-scan
suppression within a few minutes, rate limiting, and hot read caching. The nonce
was previously stored and deleted in Redis before PostgreSQL, but eviction/restart
could reject a token that remained valid in the DB, and Redis deletion could not
roll back with the database transaction.

## Decision
Use **Redis** only for ephemeral, performance-sensitive state that is not the source
of truth: **duplicate-scan locks**, **rate limiting**, and optional caches. QR token
TTL, one-time state, and atomic consumption live entirely in **PostgreSQL**. Redis
must not independently produce `QR_EXPIRED`/`QR_ALREADY_USED`; PostgreSQL is the
sole authority for the nonce. Other durable invariants still use constraints,
atomic SQL, and transactions.

## Consequences
Positive: Redis eviction/restart cannot burn or falsely reject a valid QR token;
the DB transaction alone decides consumption. Trade-off: every token issue/scan
uses PostgreSQL; Redis remains required for the duplicate window, rate limiting,
and caches.

## Rules
- Redis use cases: duplicate-scan window lock, rate limiting, read cache.
- QR token TTL and one-time nonce belong to PostgreSQL and use a guarded atomic update.
- Every correctness-critical invariant MUST also be backed by a PostgreSQL constraint/atomic update.
- Locks are short-lived and time-bounded (TTL) to avoid deadlocks on crash.
- Duplicate locks carry an owner token; only their owner may release them.
- Do not store CCCD data or QR nonces in Redis.
