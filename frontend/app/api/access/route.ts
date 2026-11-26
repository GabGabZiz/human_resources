import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders } from "@/lib/backend/session";
import { BackendUser, toAccess } from "@/lib/backend/users";

export async function GET(request: NextRequest) {
  const response = await fetch(backendUrl("/api/users"), { headers: authorizedHeaders(request, { Accept: "application/json" }), cache: "no-store" });
  const body = await readBackendBody(response);
  if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible cargar los usuarios.") }, { status: response.status });
  const access = (body as BackendUser[]).map(toAccess);
  return NextResponse.json({ access, total: access.length });
}

export async function POST(request: NextRequest) {
  const payload = await request.json() as { firstName?: string; lastName?: string; username?: string; email?: string; password?: string; role?: string; gender?: string };
  const typesResponse = await fetch(backendUrl("/api/user-types"), { headers: authorizedHeaders(request, { Accept: "application/json" }), cache: "no-store" });
  const types = await readBackendBody(typesResponse) as Array<{ id: number; name: string }>;
  const names: Record<string, string> = { admin: "ADMIN", manager: "RECRUITER", viewer: "VIEWER" };
  const type = types.find((item) => item.name === names[payload.role ?? "viewer"]);
  if (!type) return NextResponse.json({ message: "El rol seleccionado no está disponible." }, { status: 400 });
  const response = await fetch(backendUrl("/api/users"), { method: "POST", headers: authorizedHeaders(request, { Accept: "application/json", "Content-Type": "application/json" }), body: JSON.stringify({ userTypeId: type.id, firstName: payload.firstName, lastName: payload.lastName, username: payload.username, email: payload.email, gender: payload.gender || null, password: payload.password, status: true }), cache: "no-store" });
  const body = await readBackendBody(response);
  if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible crear el usuario.") }, { status: response.status });
  return NextResponse.json({ access: toAccess(body as BackendUser) }, { status: 201 });
}
