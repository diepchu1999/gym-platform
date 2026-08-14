import { z } from "zod";
import { apiRequest, idempotencyHeaders, queryString } from "../../shared/api/client";
import { pageSchema } from "../../shared/api/contracts";

export const packagePlanSchema = z.object({
  code: z.string(),
  name: z.string(),
  packageType: z.string(),
  durationDays: z.number().nullable(),
  price: z.number(),
  currency: z.string(),
  vip: z.boolean(),
  studentOnly: z.boolean(),
  active: z.boolean()
});

const orderItemSchema = z.object({
  itemType: z.string(),
  referenceCode: z.string().nullable(),
  description: z.string(),
  quantity: z.number(),
  unitPrice: z.number(),
  lineAmount: z.number()
});

export const orderSchema = z.object({
  orderCode: z.string(),
  memberCode: z.string(),
  memberName: z.string(),
  branchCode: z.string(),
  branchName: z.string(),
  orderType: z.string(),
  contractCode: z.string().nullable(),
  couponCode: z.string().nullable(),
  status: z.string(),
  subtotalAmount: z.number(),
  discountAmount: z.number(),
  totalAmount: z.number(),
  currency: z.string(),
  items: z.array(orderItemSchema),
  createdAt: z.string(),
  updatedAt: z.string()
});

export const contractSchema = z.object({
  contractCode: z.string(),
  memberCode: z.string(),
  memberName: z.string(),
  packagePlanCode: z.string(),
  packagePlanName: z.string(),
  packageType: z.string(),
  saleBranchCode: z.string(),
  saleBranchName: z.string(),
  status: z.string(),
  signedAt: z.string().nullable(),
  effectiveFrom: z.string().nullable(),
  effectiveTo: z.string().nullable(),
  totalAmount: z.number(),
  currency: z.string(),
  documentUrl: z.string().nullable(),
  createdAt: z.string(),
  updatedAt: z.string()
});

export const paymentSchema = z.object({
  paymentCode: z.string(),
  orderCode: z.string(),
  branchCode: z.string(),
  branchName: z.string(),
  contractCode: z.string().nullable(),
  classPassCode: z.string().nullable(),
  ptSessionPassCode: z.string().nullable(),
  paymentMethod: z.string(),
  paymentStatus: z.string(),
  provider: z.string().nullable(),
  providerTransactionId: z.string().nullable(),
  amount: z.number(),
  currency: z.string(),
  paidAt: z.string().nullable(),
  createdAt: z.string(),
  updatedAt: z.string()
});

export type PackagePlan = z.infer<typeof packagePlanSchema>;
export type Order = z.infer<typeof orderSchema>;
export type Contract = z.infer<typeof contractSchema>;

export function listActivePackagePlans(keyword = "", packageType?: string) {
  return apiRequest(
    `/api/v1/admin/package-plans${queryString({ packageType, isActive: true, keyword, page: 1, size: 100 })}`,
    pageSchema(packagePlanSchema)
  );
}

export function createClassPassOrder(input: {
  memberCode: string;
  branchCode: string;
  packagePlanCode: string;
  couponCode?: string;
}) {
  return apiRequest("/api/v1/admin/orders/class-pass-purchase", orderSchema, {
    method: "POST",
    headers: idempotencyHeaders("class-pass-order"),
    body: { ...input, quantity: 1, couponCode: input.couponCode || null }
  });
}

export function createPackageOrder(input: {
  memberCode: string;
  branchCode: string;
  packagePlanCode: string;
  couponCode?: string;
}) {
  return apiRequest("/api/v1/admin/orders/package-purchase", orderSchema, {
    method: "POST",
    headers: idempotencyHeaders("package-order"),
    body: { ...input, quantity: 1, couponCode: input.couponCode || null }
  });
}

export function getOrder(orderCode: string) {
  return apiRequest(`/api/v1/admin/orders/${encodeURIComponent(orderCode)}`, orderSchema);
}

export function getContract(contractCode: string) {
  return apiRequest(`/api/v1/admin/contracts/${encodeURIComponent(contractCode)}`, contractSchema);
}

export function signContract(contractCode: string) {
  return apiRequest(
    `/api/v1/admin/contracts/${encodeURIComponent(contractCode)}/sign`,
    contractSchema,
    { method: "POST" }
  );
}

export function recordCounterPayment(orderCode: string, paymentMethod: "COUNTER_CASH" | "COUNTER_CARD") {
  return apiRequest(
    `/api/v1/admin/orders/${encodeURIComponent(orderCode)}/payments/counter`,
    paymentSchema,
    {
      method: "POST",
      headers: idempotencyHeaders("counter-payment"),
      body: { paymentMethod }
    }
  );
}
