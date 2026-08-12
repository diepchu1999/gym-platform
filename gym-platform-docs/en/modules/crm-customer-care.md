# Module: CRM + Customer Care

## Purpose

Manage branch-scoped sales leads, care work, member timelines, and support
tickets. The module stores logical references to branch, member, and staff; it
does not join or write another module's schema.

## Actors and permissions

| Permission | Roles |
|---|---|
| `CRM_VIEW` | Super Admin, Operation Manager, Branch Manager, Customer Care, Sales, Receptionist, Marketing Staff |
| `CRM_LEAD_MANAGE` | Super Admin, Operation Manager, Branch Manager, Sales, Receptionist, Marketing Staff |
| `CRM_CARE_MANAGE` | Super Admin, Operation Manager, Branch Manager, Customer Care, Receptionist |
| `CRM_TICKET_CREATE` | Super Admin, Operation Manager, Branch Manager, Customer Care, Receptionist |
| `CRM_TICKET_MANAGE` | Super Admin, Operation Manager, Branch Manager, Customer Care |

Every read and write checks its permission for `branchCode`. Lead, care task,
care note, and ticket snapshot `branch_id` so branch scope does not require a
cross-schema query.

## Business codes

- Lead: `CRL-000001`.
- Care task: `CCT-000001`.
- Care note: `CCN-000001`.
- Ticket: `CRT-000001`.

The API accepts and returns business codes only; it never exposes primary keys.

## Lead

```text
NEW -> CONTACTED -> INTERESTED -> VISITED -> TRIAL_REGISTERED -> CONVERTED
  \------------- any unfinished stage may transition to LOST ------------/
CONVERTED, LOST -> terminal
```

Each step has a dedicated action and a guarded SQL update for the current
status. Conversion is allowed only from `TRIAL_REGISTERED`, requires an existing
`memberCode` through `member.api`, and records `converted_member_id`. The guard
`status='TRIAL_REGISTERED' AND converted_member_id IS NULL` prevents duplicate
and concurrent conversion. Lead conversion is audited in the same transaction.

## Care tasks and notes

Task types are `TRIAL_FOLLOWUP`, `NO_SHOW_CALL`, `RENEWAL`,
`COMPLAINT_FOLLOWUP`, and `WELCOME`.

A manually created task must reference at least one member or lead, have an
active assignee at the same branch, and have `due_at`.

```text
OPEN -> IN_PROGRESS -> DONE
OPEN/IN_PROGRESS -> CANCELLED
DONE, CANCELLED -> terminal
```

`DONE` requires a result. A care note belongs to the member timeline and
snapshots the authenticated staff member as author; the client cannot supply an
author.

P9.2 consumes `BookingNoShowRecorded` through a narrow `crm.api` port and creates
an unassigned branch-queue `NO_SHOW_CALL` task with `dueAt=noShowAt` and a
snapshotted `bookingCode`. Customer Care claims it or a manager assigns it
later; the system does not invent an employee-selection policy. Manual task
creation still requires an assignee.

Unique constraints on `source_event_id` and the booking logical reference stop
relay or event replay from creating a second task. Booking only records an
outbox event and never imports or calls CRM directly.

## Ticket

```text
NEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
IN_PROGRESS -> WAITING_CUSTOMER
WAITING_CUSTOMER -> IN_PROGRESS or RESOLVED
```

Assignment accepts only an active `assigneeEmployeeCode` assigned to the same
branch. Resolution requires resolution text; close accepts only `RESOLVED` and
is audited in the same transaction. There is no general status setter API.

## API

Base path: `/api/v1/admin/crm`.

- Leads: `POST/GET /leads`, `GET /leads/{code}`, and actions `contact`,
  `mark-interested`, `mark-visited`, `mark-trial-registered`, `convert`,
  `mark-lost`.
- Care: `POST/GET /care-tasks`, `GET /care-tasks/{code}`, actions `start`,
  `complete`, `cancel`; `POST/GET /care-notes`.
- Tickets: `POST/GET /tickets`, `GET /tickets/{code}`, actions `assign`,
  `start`, `wait-for-customer`, `resume`, `resolve`, `close`.

Search uses `count(*) OVER()` and requires `branchCode`.

## Critical tests

- A lead cannot skip stages; `CONVERTED/LOST` are terminal; duplicate conversion
  is rejected.
- A task cannot move `OPEN -> DONE`; completed tasks cannot reopen.
- A ticket cannot skip assignment/start, and close accepts only `RESOLVED`.
- The assignee must be active and assigned to the same branch.
- A system no-show task may be unassigned; a manual task may not omit its
  assignee, and replaying the same event/booking creates only one task.
- A user without branch permission receives `403`; search never returns another
  branch's data.
- Audit records exist for lead conversion and ticket closure.
