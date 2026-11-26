import { NextRequest, NextResponse } from "next/server";

const SESSION_COOKIE = "hr_session";
const PUBLIC_API_PATHS = new Set([
  "/api/auth/login",
  "/api/auth/me",
  "/api/auth/logout",
  "/api/auth/password-reset/request",
  "/api/auth/password-reset/confirm",
]);

const ADMIN_ONLY_PAGE_PREFIXES = [
  "/home/access-management",
  "/home/access",
  "/home/audit",
  "/home/logs",
];
const ADMIN_ONLY_API_PREFIXES = ["/api/access", "/api/logs"];
const WRITE_ONLY_PAGE_PREFIXES = [
  "/home/candidates/duplicates",
  "/home/postulations/intake",
  "/home/trios/create",
  "/home/dashboard/trios",
  "/home/settings",
  "/home/retention",
];

interface SessionState {
  valid: boolean;
  role?: string;
}

async function readSession(request: NextRequest): Promise<SessionState> {
  const token = request.cookies.get(SESSION_COOKIE)?.value;
  if (!token) return { valid: false };

  const backend = (process.env.BACKEND_API_URL ?? "http://localhost:8080").replace(/\/+$/, "");
  try {
    const response = await fetch(`${backend}/api/auth/me`, {
      headers: { Authorization: `Bearer ${token}`, Accept: "application/json" },
      cache: "no-store",
    });
    if (!response.ok) return { valid: false };
    const user = await response.json() as { userTypeName?: string };
    return { valid: true, role: user.userTypeName?.toUpperCase() };
  } catch {
    return { valid: false };
  }
}

function matchesPrefix(path: string, prefixes: string[]): boolean {
  return prefixes.some((prefix) => path === prefix || path.startsWith(`${prefix}/`));
}

export async function proxy(request: NextRequest) {
  const path = request.nextUrl.pathname;
  if (PUBLIC_API_PATHS.has(path)) return NextResponse.next();
  const session = await readSession(request);
  if (session.valid) {
    const adminOnly = matchesPrefix(path, ADMIN_ONLY_PAGE_PREFIXES)
      || matchesPrefix(path, ADMIN_ONLY_API_PREFIXES);
    const viewerWritePage = session.role === "VIEWER"
      && matchesPrefix(path, WRITE_ONLY_PAGE_PREFIXES);
    const viewerWriteApi = session.role === "VIEWER"
      && path.startsWith("/api/")
      && !["GET", "HEAD", "OPTIONS"].includes(request.method);
    if ((!adminOnly || session.role === "ADMIN") && !viewerWritePage && !viewerWriteApi) {
      return NextResponse.next();
    }

    if (path.startsWith("/api/")) {
      return NextResponse.json(
        { message: "No tienes permisos para acceder a este recurso." },
        { status: 403 },
      );
    }
    return NextResponse.redirect(new URL("/home/candidates?accessDenied=true", request.url));
  }

  if (path.startsWith("/api/")) {
    const response = NextResponse.json(
      { message: "La sesión es inválida o ha expirado." },
      { status: 401 },
    );
    response.cookies.delete(SESSION_COOKIE);
    return response;
  }

  const loginUrl = new URL("/auth/login", request.url);
  loginUrl.searchParams.set("next", path);
  const response = NextResponse.redirect(loginUrl);
  response.cookies.delete(SESSION_COOKIE);
  return response;
}

export const config = {
  matcher: ["/home/:path*", "/api/:path*"],
};
