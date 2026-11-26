import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders } from "@/lib/backend/session";
import { BackendUser, toAccess } from "@/lib/backend/users";
import { Access } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }
const ROLES: Access["role"][] = ["admin", "manager", "viewer"];

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as Partial<Pick<Access, "role" | "active">> & { actor?: string };
  if (payload.role && !ROLES.includes(payload.role)) return NextResponse.json({ message: "El rol seleccionado no es válido." }, { status: 400 });
  if (payload.active !== undefined && typeof payload.active !== "boolean") return NextResponse.json({ message: "El estado seleccionado no es válido." }, { status: 400 });
  const headers = authorizedHeaders(request, { Accept: "application/json" });
  const [userResponse, typesResponse] = await Promise.all([fetch(backendUrl(`/api/users/${encodeURIComponent(id)}`), { headers, cache: "no-store" }), fetch(backendUrl("/api/user-types"), { headers, cache: "no-store" })]);
  const current = await readBackendBody(userResponse) as BackendUser;
  const types = await readBackendBody(typesResponse) as Array<{ id: number; name: string }>;
  if (!userResponse.ok) return NextResponse.json({ message: "Usuario no encontrado." }, { status: userResponse.status });
  const names: Record<Access["role"], string> = { admin: "ADMIN", manager: "RECRUITER", viewer: "VIEWER" };
  const requestedRole = payload.role;
  const type = requestedRole ? types.find((item) => item.name === names[requestedRole]) : types.find((item) => item.id === current.userTypeId);
  const response = await fetch(backendUrl(`/api/users/${encodeURIComponent(id)}`), { method: "PUT", headers: authorizedHeaders(request, { Accept: "application/json", "Content-Type": "application/json" }), body: JSON.stringify({ userTypeId: type?.id, firstName: current.firstName, lastName: current.lastName, username: current.username, email: current.email, gender: current.gender, password: null, status: payload.active ?? current.status }), cache: "no-store" });
  const body = await readBackendBody(response);
  if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible actualizar el acceso.") }, { status: response.status });
  return NextResponse.json({ access: toAccess(body as BackendUser) });
}

export async function DELETE(request: NextRequest, context: RouteContext) { const { id } = await context.params; const response = await fetch(backendUrl(`/api/users/${encodeURIComponent(id)}`), { method: "DELETE", headers: authorizedHeaders(request, { Accept: "application/json" }), cache: "no-store" }); if (!response.ok) { const body = await readBackendBody(response); return NextResponse.json({ message: backendErrorMessage(body, "No fue posible eliminar el usuario.") }, { status: response.status }); } return new NextResponse(null, { status: 204 }); }
