import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, useLocation } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { getStaffSession } from "../../features/session/api";
import type { StaffSession } from "../../features/session/api";
import { BranchProvider, useBranch } from "./BranchProvider";

vi.mock("../../features/session/api", async (importOriginal) => {
  const original = await importOriginal<typeof import("../../features/session/api")>();
  return { ...original, getStaffSession: vi.fn() };
});

const getSessionMock = vi.mocked(getStaffSession);
const branchOne = { code: "BR-001", name: "Quận 1", active: true, effectivePermissions: ["MEMBER_CREATE"] };
const branchTwo = { code: "BR-002", name: "Thủ Đức", active: true, effectivePermissions: ["CHECKIN_SUPPORT"] };

function session(overrides: Partial<StaffSession>): StaffSession {
  return {
    sub: "subject",
    preferredUsername: "reception.one",
    realmRoles: ["STAFF"],
    authorities: ["ROLE_STAFF"],
    staff: { employeeCode: "STF-001", fullName: "Lễ tân Một" },
    accessScope: "BRANCH_SCOPED",
    globalPermissions: [],
    branches: [],
    ...overrides
  };
}

function Probe() {
  const value = useBranch();
  const location = useLocation();
  return (
    <div>
      <span data-testid="scope">{value.session.accessScope}</span>
      <span data-testid="branch-count">{value.activeBranches.length}</span>
      <span data-testid="selected">{value.selectedBranch?.code ?? "NONE"}</span>
      <span data-testid="url">{location.search}</span>
      <span data-testid="global-permission">{String(value.hasPermission("MEMBER_CREATE"))}</span>
      {value.activeBranches.map((branch) => (
        <button key={branch.code} onClick={() => value.selectBranch(branch.code)}>{branch.code}</button>
      ))}
    </div>
  );
}

function renderProvider(initialEntry = "/members") {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <BranchProvider><Probe /></BranchProvider>
      </MemoryRouter>
    </QueryClientProvider>
  );
}

describe("BranchProvider selection", () => {
  beforeEach(() => {
    localStorage.clear();
    getSessionMock.mockReset();
  });

  it("exposes every active branch and global permissions for GLOBAL staff", async () => {
    getSessionMock.mockResolvedValue(session({
      accessScope: "GLOBAL",
      globalPermissions: ["MEMBER_CREATE"],
      branches: [branchOne, branchTwo]
    }));
    const user = userEvent.setup();
    renderProvider();

    expect(await screen.findByTestId("scope")).toHaveTextContent("GLOBAL");
    expect(screen.getByTestId("branch-count")).toHaveTextContent("2");
    expect(screen.getByTestId("selected")).toHaveTextContent("NONE");
    expect(screen.getByTestId("global-permission")).toHaveTextContent("true");
    await user.click(screen.getByRole("button", { name: "BR-002" }));
    expect(screen.getByTestId("url")).toHaveTextContent("?branch=BR-002");
  });

  it("requires an explicit choice when branch-scoped staff has multiple branches", async () => {
    getSessionMock.mockResolvedValue(session({ branches: [branchOne, branchTwo] }));
    renderProvider();

    expect(await screen.findByTestId("scope")).toHaveTextContent("BRANCH_SCOPED");
    expect(screen.getByTestId("branch-count")).toHaveTextContent("2");
    expect(screen.getByTestId("selected")).toHaveTextContent("NONE");
  });

  it("automatically selects the only assigned branch in the URL", async () => {
    getSessionMock.mockResolvedValue(session({ branches: [branchOne] }));
    renderProvider();

    await waitFor(() => expect(screen.getByTestId("selected")).toHaveTextContent("BR-001"));
    expect(screen.getByTestId("url")).toHaveTextContent("?branch=BR-001");
  });

  it("keeps an explicit empty state for UNASSIGNED staff", async () => {
    getSessionMock.mockResolvedValue(session({ accessScope: "UNASSIGNED" }));
    renderProvider();

    expect(await screen.findByTestId("scope")).toHaveTextContent("UNASSIGNED");
    expect(screen.getByTestId("branch-count")).toHaveTextContent("0");
    expect(screen.getByTestId("selected")).toHaveTextContent("NONE");
  });
});
