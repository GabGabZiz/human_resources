import "server-only";

import { cookies } from "next/headers";
import { SESSION_COOKIE } from "@/lib/backend/session";

/**
 * Sends a request from a Next.js API route to Spring Boot while preserving the
 * authenticated application session. Browser cookies are not forwarded by
 * server-side fetch automatically, so every protected backend request must use
 * this helper.
 */
export async function authenticatedBackendFetch(
  url: string,
  init: RequestInit = {},
): Promise<Response> {
  const headers = new Headers(init.headers);
  if (!headers.has("Authorization")) {
    const token = (await cookies()).get(SESSION_COOKIE)?.value;
    if (token) headers.set("Authorization", `Bearer ${token}`);
  }
  return fetch(url, { ...init, headers });
}
