import { z } from "zod";
import { apiRequest } from "../../shared/api/client";

export const deniedReasonSchema = z.enum([
  "QR_EXPIRED",
  "QR_ALREADY_USED",
  "DUPLICATE_SCAN",
  "MEMBER_BLOCKED",
  "PACKAGE_EXPIRED",
  "TRIAL_DAILY_LIMIT_REACHED",
  "KYC_REQUIRED",
  "BRANCH_UNAVAILABLE"
]);

export const checkinScanSchema = z.object({
  result: z.enum(["ALLOWED", "DENIED"]),
  deniedReason: deniedReasonSchema.nullable(),
  checkinType: z.enum(["TRIAL", "PAID"]).nullable(),
  member: z.object({ code: z.string(), fullName: z.string() }).nullable()
});

export const checkinTokenSchema = z.object({ nonce: z.string(), expiresAt: z.string() });

export type CheckinScan = z.infer<typeof checkinScanSchema>;
export type DeniedReason = z.infer<typeof deniedReasonSchema>;

export function issueQrToken(memberCode: string, branchCode: string) {
  return apiRequest("/api/v1/checkins/qr-tokens", checkinTokenSchema, {
    method: "POST",
    body: { memberCode, branchCode }
  });
}

export function scanQrToken(nonce: string, branchCode: string, deviceId: string) {
  return apiRequest("/api/v1/checkins/scan", checkinScanSchema, {
    method: "POST",
    body: { nonce, branchCode, deviceId }
  });
}
