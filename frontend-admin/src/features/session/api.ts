import { z } from "zod";
import { apiRequest } from "../../shared/api/client";

const branchAccessSchema = z.object({
  code: z.string(),
  name: z.string(),
  active: z.boolean(),
  effectivePermissions: z.array(z.string())
});

export const staffSessionSchema = z.object({
  sub: z.string(),
  preferredUsername: z.string().nullable(),
  realmRoles: z.array(z.string()),
  authorities: z.array(z.string()),
  staff: z.object({ employeeCode: z.string(), fullName: z.string() }),
  accessScope: z.enum(["GLOBAL", "BRANCH_SCOPED", "UNASSIGNED"]),
  globalPermissions: z.array(z.string()),
  branches: z.array(branchAccessSchema)
});

export type StaffSession = z.infer<typeof staffSessionSchema>;
export type BranchAccess = z.infer<typeof branchAccessSchema>;

export function getStaffSession(): Promise<StaffSession> {
  return apiRequest("/api/v1/admin/me", staffSessionSchema);
}
