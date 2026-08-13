# ADR-0014: Admin Frontend Stack

> English version. Vietnamese (canonical): [`../../vi/decisions/adr-0014-admin-frontend-stack.md`](../../vi/decisions/adr-0014-admin-frontend-stack.md).

## Status
Accepted

## Decision
Use Vite, React Router, TanStack Query, React Hook Form, Zod, Material UI,
MUI X Data Grid Community, `oidc-client-ts`, and `react-oidc-context`.

Data Grid Community is sufficient for the first slice. Upgrade to Pro only after
a measured limitation; Pro carries a commercial license and must not become a
default dependency. API contracts are handwritten only for used endpoints and
runtime-validated with Zod.

## Consequences
This is a mature, well-documented stack for table/form-heavy admin systems. The
initial bundle is sizeable; route-level lazy loading is the next optimization as
the screen count grows.
