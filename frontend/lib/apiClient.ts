/**
 * apiClient — the single fetch wrapper every query/mutation routes through.
 * =============================================================================
 *  • Base URL from NEXT_PUBLIC_API_BASE (default http://localhost:8080/api).
 *  • Attaches `Authorization: Bearer <token>` when a token is present.
 *  • Serialises JSON bodies, parses JSON responses.
 *  • Normalises errors into a typed `ApiError` (status + parsed body message).
 *
 * Wave-2 code should NOT call fetch directly — use `api.get/post/...` (or the
 * hooks in queries.ts which wrap these). lib/ is the consumed contract.
 */

import { AUTH_STORAGE_KEY } from "./auth-storage";
import type { AuthSession } from "./types";

export const API_BASE =
  process.env.NEXT_PUBLIC_API_BASE?.replace(/\/$/, "") ||
  "http://localhost:8080/api";

export class ApiError extends Error {
  readonly status: number;
  readonly body: unknown;

  constructor(status: number, message: string, body?: unknown) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.body = body;
  }
}

/** Read the persisted token (client-side only). SSR returns null. */
function readToken(): string | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    const session = JSON.parse(raw) as Partial<AuthSession>;
    return session.token ?? null;
  } catch {
    return null;
  }
}

interface RequestOptions extends Omit<RequestInit, "body"> {
  /** JSON body — serialised automatically. Use `rawBody` for non-JSON. */
  body?: unknown;
  rawBody?: BodyInit;
  /** Override / supply a bearer token explicitly (e.g. during login flows). */
  token?: string | null;
  /** Optional query params appended to the path. */
  params?: Record<string, string | number | boolean | undefined | null>;
}

function buildUrl(
  path: string,
  params?: RequestOptions["params"],
): string {
  const url = `${API_BASE}${path.startsWith("/") ? path : `/${path}`}`;
  if (!params) return url;
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== "") {
      search.append(key, String(value));
    }
  }
  const qs = search.toString();
  return qs ? `${url}?${qs}` : url;
}

async function request<T>(
  method: string,
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const { body, rawBody, token, params, headers, ...rest } = options;

  const bearer = token !== undefined ? token : readToken();
  const finalHeaders = new Headers(headers);
  if (bearer) finalHeaders.set("Authorization", `Bearer ${bearer}`);

  let payload: BodyInit | undefined = rawBody;
  if (body !== undefined && rawBody === undefined) {
    finalHeaders.set("Content-Type", "application/json");
    payload = JSON.stringify(body);
  }
  if (!finalHeaders.has("Accept")) finalHeaders.set("Accept", "application/json");

  let res: Response;
  try {
    res = await fetch(buildUrl(path, params), {
      method,
      headers: finalHeaders,
      body: payload,
      cache: "no-store",
      ...rest,
    });
  } catch (networkErr) {
    // Network / CORS / server-down — surface as a 0-status ApiError.
    const message =
      networkErr instanceof Error ? networkErr.message : "Network request failed";
    throw new ApiError(0, message);
  }

  // 204 / empty body
  const text = await res.text();
  const data = text ? safeJsonParse(text) : undefined;

  if (!res.ok) {
    const message =
      (isRecord(data) && typeof data.message === "string" && data.message) ||
      (isRecord(data) && typeof data.error === "string" && data.error) ||
      res.statusText ||
      `Request failed with status ${res.status}`;
    throw new ApiError(res.status, message, data);
  }

  return data as T;
}

function safeJsonParse(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null;
}

export const api = {
  get: <T>(path: string, options?: RequestOptions) =>
    request<T>("GET", path, options),
  post: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>("POST", path, { ...options, body }),
  put: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>("PUT", path, { ...options, body }),
  patch: <T>(path: string, body?: unknown, options?: RequestOptions) =>
    request<T>("PATCH", path, { ...options, body }),
  delete: <T>(path: string, options?: RequestOptions) =>
    request<T>("DELETE", path, options),
};
