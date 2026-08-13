import { z } from "zod";
import { apiRequest, queryString } from "../../shared/api/client";
import { pageSchema } from "../../shared/api/contracts";

export const memberStatusSchema = z.enum([
  "REGISTERED",
  "KYC_PENDING",
  "ACTIVE",
  "INACTIVE",
  "SUSPENDED",
  "BLACKLISTED"
]);
export const genderSchema = z.enum(["MALE", "FEMALE", "OTHER"]);

export const memberListItemSchema = z.object({
  code: z.string(),
  fullName: z.string(),
  phone: z.string(),
  email: z.string().nullable(),
  gender: genderSchema.nullable(),
  status: memberStatusSchema,
  createdAt: z.string()
});

export const memberDetailSchema = memberListItemSchema.extend({
  dateOfBirth: z.string().nullable(),
  homeBranchCode: z.string(),
  homeBranchName: z.string(),
  student: z.boolean(),
  updatedAt: z.string()
});

export type MemberListItem = z.infer<typeof memberListItemSchema>;
export type MemberDetail = z.infer<typeof memberDetailSchema>;

export interface CreateMemberInput {
  code: string;
  fullName: string;
  phone: string;
  email?: string;
  gender?: z.infer<typeof genderSchema>;
  dateOfBirth?: string;
  homeBranchCode: string;
}

export function searchMembers(input: {
  keyword: string;
  branchCode?: string;
  page: number;
  size: number;
}) {
  return apiRequest(
    `/api/v1/admin/members${queryString(input)}`,
    pageSchema(memberListItemSchema)
  );
}

export function getMember(code: string) {
  return apiRequest(`/api/v1/admin/members/${encodeURIComponent(code)}`, memberDetailSchema);
}

export function createMember(input: CreateMemberInput) {
  return apiRequest("/api/v1/admin/members", memberDetailSchema, {
    method: "POST",
    body: input
  });
}

export function updateMember(code: string, input: Omit<CreateMemberInput, "code">) {
  return apiRequest(`/api/v1/admin/members/${encodeURIComponent(code)}`, memberDetailSchema, {
    method: "PATCH",
    body: input
  });
}
