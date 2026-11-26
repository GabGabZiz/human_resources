import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { SESSION_COOKIE } from "@/lib/backend/session";
import { BackendUser, toUser } from "@/lib/backend/users";
import { LoginPayload } from "@/types";

export async function POST(request: NextRequest) {
  const payload = (await request.json()) as LoginPayload;
  try {
    const backend = await fetch(backendUrl("/api/auth/login"), { method: "POST", headers: { Accept: "application/json", "Content-Type": "application/json" }, body: JSON.stringify({ identifier: payload.email, password: payload.password }), cache: "no-store" });
    const body = await readBackendBody(backend) as { token?: string; expiresAt?: string; user?: BackendUser; field?: unknown };
    if (!backend.ok || !body.token || !body.user) {
      const field = body?.field === "password" ? "password" : "email";
      return NextResponse.json(
        { message: backendErrorMessage(body, "Credenciales inválidas."), field },
        { status: backend.status },
      );
    }
    const response = NextResponse.json({ user: toUser(body.user), token: "cookie" });
    response.cookies.set(SESSION_COOKIE, body.token, { httpOnly: true, sameSite: "lax", secure: process.env.NODE_ENV === "production", path: "/", expires: body.expiresAt ? new Date(body.expiresAt) : undefined });
    return response;
  } catch {
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
