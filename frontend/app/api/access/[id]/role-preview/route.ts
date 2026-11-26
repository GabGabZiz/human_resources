import { NextRequest, NextResponse } from "next/server";
import { ROLE_DEFINITIONS } from "@/lib/mocks/access";
import { backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders } from "@/lib/backend/session";
import { BackendUser, roleFromBackend } from "@/lib/backend/users";
import { Access } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }
const ROLES: Access["role"][] = ["admin", "manager", "viewer"];

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { role?: Access["role"] };
  if (!payload.role || !ROLES.includes(payload.role)) return NextResponse.json({ message: "Selecciona un rol válido." }, { status: 400 });
  const response = await fetch(backendUrl(`/api/users/${encodeURIComponent(id)}`), { headers: authorizedHeaders(request, { Accept: "application/json" }), cache: "no-store" });
  if (!response.ok) return NextResponse.json({ message: "Usuario no encontrado." }, { status: response.status });
  const user = await readBackendBody(response) as BackendUser;
  const currentRole = roleFromBackend(user.userTypeName);
  const current = ROLE_DEFINITIONS.find((item) => item.role === currentRole)!;
  const next = ROLE_DEFINITIONS.find((item) => item.role === payload.role)!;
  const preview = { currentRole, nextRole: payload.role, gained: next.permissions.filter((permission) => !current.permissions.includes(permission)), lost: current.permissions.filter((permission) => !next.permissions.includes(permission)), retained: next.permissions.filter((permission) => current.permissions.includes(permission)) };
  return NextResponse.json({ preview });
}
