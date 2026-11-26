import { NextRequest, NextResponse } from "next/server";
import { backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders, SESSION_COOKIE } from "@/lib/backend/session";
import { BackendUser, toUser } from "@/lib/backend/users";

export async function GET(request: NextRequest) {
  const response = await fetch(backendUrl("/api/auth/me"), {
    headers: authorizedHeaders(request, { Accept: "application/json" }),
    cache: "no-store",
  });
  if (!response.ok) {
    const result = NextResponse.json({ user: null, authenticated: false });
    result.cookies.delete(SESSION_COOKIE);
    return result;
  }
  return NextResponse.json({
    user: toUser(await readBackendBody(response) as BackendUser),
    authenticated: true,
  });
}
