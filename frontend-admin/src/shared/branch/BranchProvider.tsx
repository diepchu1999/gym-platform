import { useQuery } from "@tanstack/react-query";
import { createContext, useContext, useEffect, useMemo } from "react";
import type { PropsWithChildren } from "react";
import { useSearchParams } from "react-router";
import { getStaffSession } from "../../features/session/api";
import type { BranchAccess, StaffSession } from "../../features/session/api";

const lastBranchKey = "gym-admin:last-branch";

interface BranchContextValue {
  session: StaffSession;
  selectedBranch: BranchAccess | null;
  activeBranches: BranchAccess[];
  selectBranch: (code: string) => void;
  hasPermission: (permission: string) => boolean;
  hasPermissionAt: (permission: string, branchCode: string) => boolean;
}

const BranchContext = createContext<BranchContextValue | null>(null);

export function BranchProvider({ children }: PropsWithChildren) {
  const { data: session } = useQuery({ queryKey: ["staff-session"], queryFn: getStaffSession });
  const [searchParams, setSearchParams] = useSearchParams();
  const activeBranches = useMemo(
    () => session?.branches.filter((branch) => branch.active) ?? [],
    [session]
  );
  const selectedCode = searchParams.get("branch");
  const selectedBranch = activeBranches.find((branch) => branch.code === selectedCode) ?? null;

  useEffect(() => {
    if (!session || selectedBranch || activeBranches.length === 0) {
      return;
    }
    const remembered = localStorage.getItem(lastBranchKey);
    const fallback = activeBranches.find((branch) => branch.code === remembered)
      ?? (activeBranches.length === 1 ? activeBranches[0] : null);
    if (fallback) {
      const next = new URLSearchParams(searchParams);
      next.set("branch", fallback.code);
      setSearchParams(next, { replace: true });
    }
  }, [activeBranches, searchParams, selectedBranch, session, setSearchParams]);

  if (!session) {
    return null;
  }

  const selectBranch = (code: string) => {
    const next = new URLSearchParams(searchParams);
    next.set("branch", code);
    localStorage.setItem(lastBranchKey, code);
    setSearchParams(next);
  };
  const hasPermission = (permission: string) =>
    session.globalPermissions.includes(permission)
    || selectedBranch?.effectivePermissions.includes(permission)
    || false;
  const hasPermissionAt = (permission: string, branchCode: string) =>
    session.globalPermissions.includes(permission)
    || session.branches.find((branch) => branch.code === branchCode)
      ?.effectivePermissions.includes(permission)
    || false;

  return (
    <BranchContext.Provider
      value={{ session, selectedBranch, activeBranches, selectBranch, hasPermission, hasPermissionAt }}
    >
      {children}
    </BranchContext.Provider>
  );
}

export function useBranch(): BranchContextValue {
  const value = useContext(BranchContext);
  if (!value) {
    throw new Error("useBranch must be used within BranchProvider");
  }
  return value;
}
