import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { MemoryRouter, Route, Routes } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { server } from "../test/server";
import { FeedbackProvider } from "../shared/feedback/FeedbackProvider";
import { SalePage } from "./SalePage";

vi.mock("../shared/auth/oidc", () => ({
  currentAccessToken: vi.fn().mockResolvedValue("staff-token"),
  renewAccessToken: vi.fn()
}));

vi.mock("../shared/branch/BranchProvider", () => ({
  useBranch: () => ({
    selectedBranch: { code: "BR-001", name: "Quận 1", active: true, effectivePermissions: ["PACKAGE_SELL", "PAYMENT_RECORD"] },
    hasPermission: (permission: string) => ["PACKAGE_SELL", "PAYMENT_RECORD"].includes(permission)
  })
}));

const timestamp = "2026-08-13T00:00:00Z";
const member = {
  code: "MEM-001",
  fullName: "Nguyễn Văn An",
  phone: "0901234567",
  email: "an@example.com",
  gender: "MALE",
  status: "ACTIVE",
  createdAt: timestamp,
  dateOfBirth: "1995-01-01",
  homeBranchCode: "BR-001",
  homeBranchName: "Quận 1",
  student: false,
  updatedAt: timestamp
};
const packagePlan = {
  code: "PLAN-MONTHLY",
  name: "Gói tháng",
  packageType: "MONTHLY",
  durationDays: 30,
  price: 1_000_000,
  currency: "VND",
  vip: false,
  studentOnly: false,
  active: true
};

function order(status: string) {
  return {
    orderCode: "ORD-001",
    memberCode: member.code,
    memberName: member.fullName,
    branchCode: "BR-001",
    branchName: "Quận 1",
    orderType: "PACKAGE",
    contractCode: "CTR-001",
    couponCode: null,
    status,
    subtotalAmount: 1_000_000,
    discountAmount: 0,
    totalAmount: 1_000_000,
    currency: "VND",
    items: [{
      itemType: "PACKAGE",
      referenceCode: packagePlan.code,
      description: packagePlan.name,
      quantity: 1,
      unitPrice: 1_000_000,
      lineAmount: 1_000_000
    }],
    createdAt: timestamp,
    updatedAt: timestamp
  };
}

function contract(signed: boolean) {
  return {
    contractCode: "CTR-001",
    memberCode: member.code,
    memberName: member.fullName,
    packagePlanCode: packagePlan.code,
    packagePlanName: packagePlan.name,
    packageType: packagePlan.packageType,
    saleBranchCode: "BR-001",
    saleBranchName: "Quận 1",
    status: "PENDING_SIGNATURE",
    signedAt: signed ? timestamp : null,
    effectiveFrom: null,
    effectiveTo: null,
    totalAmount: 1_000_000,
    currency: "VND",
    documentUrl: null,
    createdAt: timestamp,
    updatedAt: timestamp
  };
}

function envelope(data: unknown, code = "OK", message = "OK") {
  return { success: true, code, message, data, timestamp };
}

function commonReadHandlers() {
  return [
    http.get("/api/v1/admin/members/MEM-001", () => HttpResponse.json(envelope(member))),
    http.get("/api/v1/admin/package-plans", () => HttpResponse.json(envelope({
      items: [packagePlan],
      total: 1,
      page: 1,
      size: 100,
      totalPages: 1,
      hasNext: false,
      hasPrevious: false
    })))
  ];
}

function renderSalePage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <FeedbackProvider>
        <MemoryRouter initialEntries={["/members/MEM-001/sale?branch=BR-001"]}>
          <Routes>
            <Route path="/members/:code/sale" element={<SalePage />} />
          </Routes>
        </MemoryRouter>
      </FeedbackProvider>
    </QueryClientProvider>
  );
}

async function selectPlanAndCreate(user: ReturnType<typeof userEvent.setup>) {
  await user.click(await screen.findByLabelText("Gói tập"));
  await user.click(screen.getByRole("option", { name: /Gói tháng/ }));
  await user.click(screen.getByRole("button", { name: "Tạo đơn và hợp đồng" }));
}

describe("counter package sale", () => {
  beforeEach(() => server.use(...commonReadHandlers()));

  it("creates the order, signs the contract, and records counter payment", async () => {
    let signed = false;
    let paid = false;
    server.use(
      http.post("/api/v1/admin/orders/package-purchase", async ({ request }) => {
        expect(request.headers.get("Idempotency-Key")).toMatch(/^package-order-/);
        expect(await request.json()).toEqual({
          memberCode: "MEM-001",
          branchCode: "BR-001",
          packagePlanCode: "PLAN-MONTHLY",
          quantity: 1,
          couponCode: null
        });
        return HttpResponse.json(envelope(order("PENDING_PAYMENT"), "ORDER_CREATED", "Order created"));
      }),
      http.get("/api/v1/admin/orders/ORD-001", () => HttpResponse.json(envelope(order(paid ? "PAID" : "PENDING_PAYMENT")))),
      http.get("/api/v1/admin/contracts/CTR-001", () => HttpResponse.json(envelope(contract(signed)))),
      http.post("/api/v1/admin/contracts/CTR-001/sign", () => {
        signed = true;
        return HttpResponse.json(envelope(contract(true), "CONTRACT_SIGNED", "Contract signed"));
      }),
      http.post("/api/v1/admin/orders/ORD-001/payments/counter", async ({ request }) => {
        expect(request.headers.get("Idempotency-Key")).toMatch(/^counter-payment-/);
        expect(await request.json()).toEqual({ paymentMethod: "COUNTER_CASH" });
        paid = true;
        return HttpResponse.json(envelope({
          paymentCode: "PAY-001",
          orderCode: "ORD-001",
          branchCode: "BR-001",
          branchName: "Quận 1",
          contractCode: "CTR-001",
          classPassCode: null,
          ptSessionPassCode: null,
          paymentMethod: "COUNTER_CASH",
          paymentStatus: "PAID",
          provider: null,
          providerTransactionId: null,
          amount: 1_000_000,
          currency: "VND",
          paidAt: timestamp,
          createdAt: timestamp,
          updatedAt: timestamp
        }, "PAYMENT_RECORDED", "Payment recorded"));
      })
    );
    const user = userEvent.setup();
    renderSalePage();

    await selectPlanAndCreate(user);
    expect(await screen.findByText("Đơn ORD-001")).toBeInTheDocument();

    await user.click(await screen.findByRole("button", { name: "Xác nhận đã ký" }));
    await waitFor(() => expect(screen.getByRole("button", { name: "Xác nhận đã thu tiền" })).toBeEnabled());
    await user.click(screen.getByRole("button", { name: "Xác nhận đã thu tiền" }));

    expect(await screen.findByText("Đã thu tiền, mã thanh toán PAY-001")).toBeInTheDocument();
    expect(await screen.findByText("Đơn đã thanh toán và quyền lợi đã được kích hoạt.")).toBeInTheDocument();
  });

  it("shows the backend conflict message beside the failed operation", async () => {
    server.use(http.post("/api/v1/admin/orders/package-purchase", () => HttpResponse.json({
      code: "ORDER_CONFLICT",
      message: "Đơn cùng nội dung vừa được tạo, vui lòng tải lại",
      timestamp
    }, { status: 409 })));
    const user = userEvent.setup();
    renderSalePage();

    await selectPlanAndCreate(user);

    expect(await screen.findByText("Đơn cùng nội dung vừa được tạo, vui lòng tải lại")).toBeInTheDocument();
  });
});
