import { z } from "zod";
import { currentAccessToken, renewAccessToken } from "../auth/oidc";

const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "");

const errorEnvelopeSchema = z.object({
  code: z.string().catch("UNKNOWN_ERROR"),
  message: z.string().catch("Yêu cầu không thể hoàn tất"),
  timestamp: z.string().optional()
});

export class ApiError extends Error {
  constructor(
    readonly httpStatus: number,
    readonly code: string,
    message: string,
    readonly timestamp?: string
  ) {
    super(message);
    this.name = "ApiError";
  }
}

interface RequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
}

export async function apiRequest<T>(
  path: string,
  dataSchema: z.ZodType<T>,
  options: RequestOptions = {}
): Promise<T> {
  return execute(path, dataSchema, options, true);
}

async function execute<T>(
  path: string,
  dataSchema: z.ZodType<T>,
  options: RequestOptions,
  allowAuthRetry: boolean
): Promise<T> {
  const token = await currentAccessToken();
  const headers = new Headers(options.headers);
  headers.set("Accept", "application/json");
  if (options.body !== undefined) {
    headers.set("Content-Type", "application/json");
  }
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  let response: Response;
  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      ...options,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body)
    });
  } catch {
    throw new ApiError(0, "NETWORK_ERROR", "Không thể kết nối tới máy chủ");
  }

  if (response.status === 401 && allowAuthRetry) {
    const renewedToken = await renewAccessToken();
    if (renewedToken) {
      return execute(path, dataSchema, options, false);
    }
  }

  const payload: unknown = await response.json().catch(() => null);
  if (!response.ok) {
    const parsed = errorEnvelopeSchema.safeParse(payload);
    throw new ApiError(
      response.status,
      parsed.success ? parsed.data.code : `HTTP_${response.status}`,
      parsed.success ? parsed.data.message : "Yêu cầu không thể hoàn tất",
      parsed.success ? parsed.data.timestamp : undefined
    );
  }

  const envelope = z
    .object({
      success: z.literal(true),
      code: z.string(),
      message: z.string(),
      data: dataSchema,
      timestamp: z.string()
    })
    .parse(payload);
  return envelope.data;
}

export function queryString(values: Record<string, string | number | boolean | null | undefined>): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== null && value !== undefined && value !== "") {
      params.set(key, String(value));
    }
  }
  const serialized = params.toString();
  return serialized ? `?${serialized}` : "";
}

export function idempotencyHeaders(prefix: string): HeadersInit {
  return { "Idempotency-Key": `${prefix}-${crypto.randomUUID()}` };
}
