# Business Rules

## Membership & Branch Access

BR-001: All main gym packages are valid across all branches.

BR-002: Monthly, quarterly, and yearly packages have unlimited daily check-in.

BR-003: The system must still prevent duplicate QR scans within a short time window, even when the package has unlimited check-in.

BR-004: The system should track home branch, sale branch, and actual check-in branch separately for reporting.

BR-067: A member in `INACTIVE` or `SUSPENDED` status may be restored to
`ACTIVE` by an authorized manager with a required reason, and the action must be
audited. A `BLACKLISTED` member cannot be restored through the system. Restoring
the member changes only the member status; it does not reactivate an expired,
cancelled, or suspended membership or contract.

## Trial Package

BR-005: Trial package is free for 7 days.

BR-006: Trial requires approved CCCD KYC before activation.

BR-007: One CCCD can be used for a trial only once; additionally, each member can
receive a trial only once, even if another CCCD could be used.

BR-008: Trial allows 1 gym check-in per day.

BR-009: Trial has no time-window restriction because the gym operates 24/24.

BR-010: Trial includes exactly 1 group class trial session.

BR-011: Trial does not include private room, massage VIP benefit, or free PT.

## VIP

BR-012: VIP members can use private rooms only through booking.

BR-013: VIP private room usage is controlled by monthly hour quota.

BR-014: One private room booking can be at most 2 hours.

BR-015: VIP members get 3 free massage bookings per week.

BR-016: After the 3 free weekly massage bookings are used, further massage bookings require payment.

## Booking Common Rules

BR-017: Booking resources cannot overlap for the same resource.

BR-018: Member should not be able to book overlapping sessions for themselves.

BR-019: Customer can cancel at least 10 hours before start time to receive refund/session/quota back.

BR-020: Cancellation within 10 hours before start time is non-refundable unless cancellation is caused by gym-side issue.

BR-021: If customer does not arrive at booking time, CSKH calls to confirm and can hold the slot for up to 30 minutes.

BR-022: After 30 minutes without arrival, booking becomes NO_SHOW.

BR-023: No-show does not refund payment/session/quota.

BR-024: If gym cancels due to PT unavailable, room maintenance, class cancellation, or system issue, customer should receive refund/session/quota back.

BR-055: Customers must book at least 30 minutes before the start time, so the branch has time to clean up and prepare.

## Incidents During an Ongoing Session

BR-056: BR-057 to BR-059 apply only once the session HAS STARTED, meaning the customer has checked in. Before that point, gym-side cancellation still follows BR-024.

BR-057: When an ongoing session must stop midway, the default is no refund of money, session, or quota, including when the customer chooses to stop.

BR-058: Full (100%) refund exceptions: (a) serious customer injury caused by staff negligence or poor service; (b) facility failures such as flooding or power outage. The receptionist raises the request, and branch manager approval is mandatory before any refund is issued.

BR-059: If the trainer has an emergency and must leave midway, the customer receives no refund but is reassigned to another available trainer to continue the session on the spot. If no trainer is available, the customer receives compensation equivalent to the session price; the redemption instrument (voucher, loyalty points, or another form) is defined by the gym and will be implemented later. The session is not rescheduled to another day, because the time already trained cannot be undone.

BR-066: For a BR-058 refund request, the system must not restore money, a
session, or quota before an authorized manager approves it. On approval, the
system restores exactly the entitlements recorded when the interruption
occurred and creates a `PENDING` manual refund voucher for the full remaining
refundable amount; it must not silently reduce the amount when paid funds are
insufficient. An accountant other than the approver pays the customer outside
the system and then marks the voucher `COMPLETED` with a note. Rejection is a
terminal decision and restores no entitlement.

## Group Class

BR-025: Group class is an add-on service and is sold by number of sessions.

BR-026: Member needs active class pass or trial class benefit to book group class.

BR-027: Group class has schedule, instructor, room, and capacity.

BR-068: When a BR-058 incident interrupts a group-class session that has already
started, staff records the incident once at class-session level. The system
creates a separate recovery or refund request for every checked-in member and
groups those requests for manager review. Members who have not checked in are
outside this flow and follow the applicable no-show or gym-cancellation rules.
Approving or rejecting the group must apply atomically to every request in it.

BR-028: Do not allow booking when class is full.

BR-029: Do not allow instructor or room schedule conflict.

## PT Booking

BR-030: PT is 1-on-1.

BR-031: One PT session is 90 minutes by default.

BR-032: PT booking is only available from 06:00 to 22:00.

BR-033: Gym operates 24/24 but PT service does not.

BR-034: Customer can pay online or at counter based on 1-session PT price.

BR-035: PT rating must be anonymous to PT but visible to manager for internal handling.

BR-060: When a trainer is promoted to a new tier, a PT pass from the previous tier may continue to book that trainer if that same pass already has at least one completed session with the trainer. Existing bookings are unaffected. Without a completed session, the member must use a pass for the new tier or select another trainer within the pass tier. This grandfathered entitlement ends when the pass is exhausted or expires.

## Private Room

BR-036: Private room is a limited resource and must be booked by hour.

BR-037: Each private room has branch, room status, availability, and booking schedule.

BR-038: Private room cannot be booked while under maintenance, closed, cleaning, or already booked.

BR-061: A VIP member with insufficient monthly private-room quota may still book a room. The system consumes all remaining quota minutes for the booking month and charges only for the excess time at the room's hourly rate. If that charge is not paid within the hold period, the booking expires and all held quota minutes are returned to the member.

BR-062: A non-VIP member may book a private room by paying for the full usage duration at the room's hourly rate; no private-room quota is allocated or consumed.

## Massage

BR-039: Massage service is available to VIP members with 3 free sessions per week.

BR-040: Massage duration follows operational process and can be configured internally per service type.

BR-041: Massage booking must avoid staff and room schedule conflicts.

BR-063: A non-VIP member may book a massage service by paying the full service price; no free massage entitlement is allocated or consumed. The weekly free-massage entitlement in BR-039 applies only to VIP members and does not restrict non-VIP members from accessing paid massage services.

BR-069: When a massage booking that used a weekly free session is interrupted
under BR-058 and its recovery request is approved, the system grants one
single-use recovery credit instead of returning the session to a past week. The
credit is consumed before weekly quota on the member's next massage booking, is
valid for at most 30 days after approval, and cannot outlive the VIP membership
that produced the original free session. Each interruption may grant at most one
recovery credit.

## Contract & Payment

BR-042: Contract does not need manager approval.

BR-043: Contract can become active after customer signature/confirmation and valid payment.

BR-044: Installment is only available for quarterly and yearly packages.

BR-045: Installment is handled by finance providers such as FE Credit or Home Credit.

BR-046: The gym treats an installment as valid payment only after the finance
provider has disbursed it and the application is `DISBURSED`. `APPROVED` means
the application was approved, but funds have not reached the gym, so the
contract/membership must not be activated yet.

This is a project-owner decision to avoid activating service before the gym has
actually received the funds.

## Product, Inventory, Pantry

BR-047: Partner products are purchased and stocked by the gym.

BR-048: Inventory must be tracked per branch.

BR-049: Selling product or pantry item must deduct stock atomically.

BR-050: Pantry sells to all members from 06:00 to 22:00.

BR-051: Pantry food/drink items should support expiry date and batch/lot tracking.

BR-064: For batch-tracked products, the system must not sell, transfer, or issue stock from a batch whose expiry date is earlier than the transaction date, determined in the Asia/Ho_Chi_Minh time zone. A batch without an expiry date is treated as having no expiry and is not blocked by this rule. This rule does not apply to stock adjustments that write off expired goods: staff must still be able to remove expired stock with a recorded reason.

## Promotion

BR-065: When a coupon is applied to an unpaid order, the system reserves one coupon usage for up to 30 minutes. If the reservation expires or the order is cancelled before payment, the usage is released and may be used again, and that order can no longer be paid at the discounted price; the customer must create a new order or reapply the coupon if usages remain. Once the order has been paid, the usage is considered consumed and is not restored after either a full or partial refund. The 30-minute limit applies only to the coupon reservation; it does not expire the order or change the order lifecycle.

## Equipment

BR-052: Equipment is tracked by branch, area/room, status, quantity or asset code, and maintenance history.

BR-053: Equipment can be reported as broken by staff or members.

BR-054: Maintenance ticket should track assignee, status, cost, and resolution.
