import { z } from "zod";
import { apiRequest, queryString } from "../../shared/api/client";
import { listSchema, pageSchema } from "../../shared/api/contracts";

export const classSessionSchema = z.object({
  code: z.string(),
  classTypeCode: z.string(),
  classTypeName: z.string(),
  branchCode: z.string(),
  branchName: z.string(),
  roomCode: z.string(),
  roomName: z.string(),
  instructorEmployeeCode: z.string(),
  instructorName: z.string(),
  startTime: z.string(),
  endTime: z.string(),
  capacity: z.number(),
  bookedCount: z.number(),
  status: z.string(),
  createdAt: z.string(),
  updatedAt: z.string()
});

export const classTypeSchema = z.object({
  code: z.string(),
  name: z.string(),
  description: z.string().nullable(),
  createdAt: z.string(),
  updatedAt: z.string()
});

export const classBookingSchema = z.object({
  bookingCode: z.string(),
  sessionCode: z.string(),
  memberCode: z.string(),
  memberName: z.string(),
  classPassCode: z.string().nullable(),
  entitlementType: z.string(),
  attendanceStatus: z.string(),
  entitlementRestoredAt: z.string().nullable(),
  createdAt: z.string()
});

const classPassEntitlementSchema = z.object({
  passCode: z.string(),
  classTypeCode: z.string(),
  classTypeName: z.string(),
  totalSessions: z.number(),
  remainingSessions: z.number(),
  validFrom: z.string(),
  validTo: z.string(),
  status: z.string()
});

export const memberGroupClassEntitlementsSchema = z.object({
  memberCode: z.string(),
  asOf: z.string(),
  classPasses: z.array(classPassEntitlementSchema),
  trial: z.object({ status: z.enum(["AVAILABLE", "USED", "INACTIVE"]), remainingSessions: z.number() })
});

const cancellationSchema = z.object({
  bookingCode: z.string(),
  status: z.string(),
  entitlementRestored: z.boolean()
});

export type ClassSession = z.infer<typeof classSessionSchema>;
export type ClassBooking = z.infer<typeof classBookingSchema>;
export type MemberGroupClassEntitlements = z.infer<typeof memberGroupClassEntitlementsSchema>;

export function listClassSessions(input: {
  branchCode: string;
  classTypeCode?: string;
  status?: string;
  fromTime: string;
  toTime: string;
}) {
  return apiRequest(
    `/api/v1/admin/group-classes/sessions${queryString({ ...input, page: 1, size: 100 })}`,
    pageSchema(classSessionSchema)
  );
}

export function listClassTypes(branchCode: string) {
  return apiRequest(
    `/api/v1/admin/group-classes/types${queryString({ branchCode, page: 1, size: 100 })}`,
    pageSchema(classTypeSchema)
  );
}

export function getClassSession(sessionCode: string) {
  return apiRequest(
    `/api/v1/admin/group-classes/sessions/${encodeURIComponent(sessionCode)}`,
    classSessionSchema
  );
}

export function listClassBookings(sessionCode: string) {
  return apiRequest(
    `/api/v1/admin/group-classes/sessions/${encodeURIComponent(sessionCode)}/bookings`,
    listSchema(classBookingSchema)
  );
}

export function getMemberGroupClassEntitlements(memberCode: string, branchCode: string) {
  return apiRequest(
    `/api/v1/admin/members/${encodeURIComponent(memberCode)}/entitlements/group-class${queryString({ branchCode })}`,
    memberGroupClassEntitlementsSchema
  );
}

export function bookClassSession(input: {
  sessionCode: string;
  memberCode: string;
  classPassCode: string | null;
}) {
  return apiRequest(
    `/api/v1/admin/group-classes/sessions/${encodeURIComponent(input.sessionCode)}/bookings`,
    classBookingSchema,
    { method: "POST", body: { memberCode: input.memberCode, classPassCode: input.classPassCode } }
  );
}

export function markClassAttendance(bookingCode: string, action: "CHECK_IN" | "NO_SHOW") {
  return apiRequest(
    `/api/v1/admin/group-classes/bookings/${encodeURIComponent(bookingCode)}/attendance`,
    classBookingSchema,
    { method: "POST", body: { action } }
  );
}

export function cancelClassBooking(
  bookingCode: string,
  origin: "member" | "gym",
  reason: string
) {
  const action = origin === "member" ? "cancel-member-request" : "cancel-by-gym";
  return apiRequest(
    `/api/v1/admin/group-classes/bookings/${encodeURIComponent(bookingCode)}/${action}`,
    cancellationSchema,
    { method: "POST", body: { reason } }
  );
}

export function completeClassSession(sessionCode: string) {
  return apiRequest(
    `/api/v1/admin/group-classes/sessions/${encodeURIComponent(sessionCode)}/complete`,
    classSessionSchema,
    { method: "POST" }
  );
}

export function transitionClassSession(
  sessionCode: string,
  action: "open" | "start"
) {
  return apiRequest(
    `/api/v1/admin/group-classes/sessions/${encodeURIComponent(sessionCode)}/${action}`,
    classSessionSchema,
    { method: "POST" }
  );
}
