import { z } from "zod";
import { apiRequest } from "../../shared/api/client";
import { listSchema } from "../../shared/api/contracts";

export const kycRequestSchema = z.object({
  requestCode: z.string(),
  memberCode: z.string(),
  homeBranchCode: z.string(),
  identityType: z.string(),
  identityNumberMasked: z.string(),
  frontImageKey: z.string(),
  backImageKey: z.string(),
  status: z.enum(["PENDING", "APPROVED", "REJECTED", "REQUEST_RESUBMIT", "EXPIRED"]),
  submittedAt: z.string(),
  reviewedAt: z.string().nullable(),
  rejectionReason: z.string().nullable(),
  createdAt: z.string(),
  updatedAt: z.string()
});

export type KycRequest = z.infer<typeof kycRequestSchema>;

export interface SubmitKycInput {
  identityNumber: string;
  frontImageKey: string;
  backImageKey: string;
}

export function listMemberKyc(memberCode: string) {
  return apiRequest(
    `/api/v1/admin/members/${encodeURIComponent(memberCode)}/kyc-requests`,
    listSchema(kycRequestSchema)
  );
}

export function submitKyc(memberCode: string, input: SubmitKycInput) {
  return apiRequest(
    `/api/v1/admin/members/${encodeURIComponent(memberCode)}/kyc-requests`,
    kycRequestSchema,
    { method: "POST", body: input }
  );
}

export function reviewKyc(
  requestCode: string,
  action: "approve" | "reject" | "request-resubmit",
  reason?: string
) {
  return apiRequest(
    `/api/v1/admin/kyc-requests/${encodeURIComponent(requestCode)}/${action}`,
    kycRequestSchema,
    { method: "POST", body: action === "approve" ? undefined : { reason } }
  );
}
