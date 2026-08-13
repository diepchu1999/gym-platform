import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { z } from "zod";
import { currentAccessToken, renewAccessToken } from "../auth/oidc";
import { server } from "../../test/server";
import { ApiError, apiRequest } from "./client";

vi.mock("../auth/oidc", () => ({
  currentAccessToken: vi.fn(),
  renewAccessToken: vi.fn()
}));

const currentTokenMock = vi.mocked(currentAccessToken);
const renewTokenMock = vi.mocked(renewAccessToken);
const resultSchema = z.object({ value: z.string() });

function success(data: unknown) {
  return HttpResponse.json({
    success: true,
    code: "OK",
    message: "OK",
    data,
    timestamp: "2026-08-13T00:00:00Z"
  });
}

describe("apiRequest error normalization", () => {
  beforeEach(() => {
    currentTokenMock.mockReset();
    renewTokenMock.mockReset();
    currentTokenMock.mockResolvedValue("old-token");
  });

  it("renews a 401 and retries exactly once", async () => {
    let calls = 0;
    renewTokenMock.mockResolvedValue("renewed-token");
    server.use(http.get("/api/test", ({ request }) => {
      calls += 1;
      if (calls === 1) {
        expect(request.headers.get("Authorization")).toBe("Bearer old-token");
        return HttpResponse.json({ code: "UNAUTHORIZED", message: "Phiên đã hết hạn" }, { status: 401 });
      }
      return success({ value: "retried" });
    }));

    await expect(apiRequest("/api/test", resultSchema)).resolves.toEqual({ value: "retried" });
    expect(renewTokenMock).toHaveBeenCalledTimes(1);
    expect(calls).toBe(2);
  });

  it.each([
    [403, "FORBIDDEN", "Bạn không có quyền thực hiện"],
    [409, "RESOURCE_CONFLICT", "Dữ liệu vừa được người khác cập nhật"],
    [400, "VALIDATION_ERROR", "Chi nhánh không hợp lệ"]
  ])("preserves backend code and message for HTTP %i", async (status, code, message) => {
    server.use(http.get("/api/test", () => HttpResponse.json({ code, message }, { status })));

    const error = await apiRequest("/api/test", resultSchema).catch((caught: unknown) => caught);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({ httpStatus: status, code, message });
    expect(renewTokenMock).not.toHaveBeenCalled();
  });

  it("normalizes a network failure", async () => {
    server.use(http.get("/api/test", () => HttpResponse.error()));

    await expect(apiRequest("/api/test", resultSchema)).rejects.toMatchObject({
      httpStatus: 0,
      code: "NETWORK_ERROR",
      message: "Không thể kết nối tới máy chủ"
    });
  });

  it("normalizes a malformed 5xx response", async () => {
    server.use(http.get("/api/test", () => new HttpResponse("upstream unavailable", { status: 503 })));

    await expect(apiRequest("/api/test", resultSchema)).rejects.toMatchObject({
      httpStatus: 503,
      code: "HTTP_503",
      message: "Yêu cầu không thể hoàn tất"
    });
  });

  it("rejects a success payload that violates the runtime schema", async () => {
    server.use(http.get("/api/test", () => success({ value: 42 })));

    await expect(apiRequest("/api/test", resultSchema)).rejects.toBeInstanceOf(z.ZodError);
  });
});
