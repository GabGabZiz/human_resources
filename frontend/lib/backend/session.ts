import { NextRequest } from "next/server";
export const SESSION_COOKIE = "hr_session";
export function authorizedHeaders(request: NextRequest, base: HeadersInit = {}): Headers { const headers = new Headers(base); const token = request.cookies.get(SESSION_COOKIE)?.value; if (token) headers.set("Authorization", `Bearer ${token}`); return headers; }
