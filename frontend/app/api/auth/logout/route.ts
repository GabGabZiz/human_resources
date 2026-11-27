import { NextRequest, NextResponse } from "next/server";
import { backendUrl } from "@/lib/backend/client";
import { authorizedHeaders, SESSION_COOKIE } from "@/lib/backend/session";

export async function POST(request: NextRequest) {
  try {
    await fetch(backendUrl("/api/auth/logout"), {
      method: "POST",
      headers: authorizedHeaders(request),
      cache: "no-store",
    });
  } finally {
    const response = NextResponse.json({ success: true });
    response.cookies.set(SESSION_COOKIE, "", {
      httpOnly: true,
      sameSite: "lax",
      secure: process.env.NODE_ENV === "production",
      expires: new Date(0),
      path: "/",
    });
    return response;
  }
}
