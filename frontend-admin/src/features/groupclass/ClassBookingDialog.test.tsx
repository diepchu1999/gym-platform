import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { useState } from "react";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { FeedbackProvider } from "../../shared/feedback/FeedbackProvider";
import { server } from "../../test/server";
import { ClassBookingDialog } from "./ClassBookingDialog";
import type { ClassSession } from "./api";

vi.mock("../../shared/auth/oidc", () => ({
  currentAccessToken: vi.fn().mockResolvedValue("staff-token"),
  renewAccessToken: vi.fn()
}));

vi.mock("../../shared/branch/BranchProvider", () => ({
  useBranch: () => ({ selectedBranch: { code: "BR-001", name: "Quận 1" } })
}));

const timestamp = "2026-08-14T03:00:00Z";
const session: ClassSession = {
  code: "GCS-000001", classTypeCode: "GCT-YOGA", classTypeName: "Yoga",
  branchCode: "BR-001", branchName: "Quận 1", roomCode: "ROOM-01", roomName: "Phòng Yoga",
  instructorEmployeeCode: "STF-001", instructorName: "Trần Huấn Luyện",
  startTime: "2026-08-15T10:00:00+07:00", endTime: "2026-08-15T11:00:00+07:00",
  capacity: 20, bookedCount: 5, status: "OPEN_FOR_BOOKING", createdAt: timestamp, updatedAt: timestamp
};
const entitlement = {
  memberCode: "MEM-001", asOf: timestamp,
  classPasses: [{ passCode: "GCP-001", classTypeCode: "GCT-YOGA", classTypeName: "Yoga", totalSessions: 10, remainingSessions: 4, validFrom: timestamp, validTo: "2026-12-01T00:00:00Z", status: "ACTIVE" }],
  trial: { status: "INACTIVE", remainingSessions: 0 }
};
const booking = {
  bookingCode: "BKG-001", sessionCode: session.code, memberCode: "MEM-001", memberName: "Nguyễn Văn An",
  classPassCode: "GCP-001", entitlementType: "CLASS_PASS", attendanceStatus: "BOOKED", entitlementRestoredAt: null, createdAt: timestamp
};
const envelope = (data: unknown) => ({ success: true, code: "OK", message: "OK", data, timestamp });

function Harness() {
  const [open, setOpen] = useState(true);
  return <ClassBookingDialog open={open} onClose={() => setOpen(false)} presetMemberCode="MEM-001" presetSession={session} />;
}

function renderDialog() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(<QueryClientProvider client={client}><FeedbackProvider><MemoryRouter><Harness /></MemoryRouter></FeedbackProvider></QueryClientProvider>);
}

describe("class booking dialog", () => {
  beforeEach(() => {
    server.use(http.get("/api/v1/admin/members/MEM-001/entitlements/group-class", () => HttpResponse.json(envelope(entitlement))));
  });

  it("books with the explicitly selected class pass", async () => {
    server.use(http.post("/api/v1/admin/group-classes/sessions/GCS-000001/bookings", async ({ request }) => {
      expect(await request.json()).toEqual({ memberCode: "MEM-001", classPassCode: "GCP-001" });
      return HttpResponse.json(envelope(booking));
    }));
    const user = userEvent.setup();
    renderDialog();

    await user.click(await screen.findByRole("button", { name: /Yoga · còn 4\/10 lượt/ }));
    await user.click(screen.getByRole("button", { name: "Xác nhận đặt lớp" }));

    expect(await screen.findByText("Đã giữ chỗ BKG-001")).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("refetches and infers the outcome from data after a 409", async () => {
    server.use(
      http.post("/api/v1/admin/group-classes/sessions/GCS-000001/bookings", () => HttpResponse.json({ code: "BOOKING_CONFLICT", message: "opaque backend message", timestamp }, { status: 409 })),
      http.get("/api/v1/admin/group-classes/sessions/GCS-000001", () => HttpResponse.json(envelope({ ...session, bookedCount: 6 }))),
      http.get("/api/v1/admin/group-classes/sessions/GCS-000001/bookings", () => HttpResponse.json(envelope({ items: [booking], total: 1 })))
    );
    const user = userEvent.setup();
    renderDialog();

    await user.click(await screen.findByRole("button", { name: /Yoga · còn 4\/10 lượt/ }));
    await user.click(screen.getByRole("button", { name: "Xác nhận đặt lớp" }));

    expect(await screen.findByText("Hội viên đã có trong danh sách lớp. Dữ liệu vừa được làm mới.")).toBeInTheDocument();
    expect(screen.queryByText("opaque backend message")).not.toBeInTheDocument();
  });
});
