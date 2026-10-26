import { NextRequest, NextResponse } from "next/server";
import { mockUpdateAccess } from "@/lib/mocks/access";
import { mockAddLog } from "@/lib/mocks/logs";
import { Access } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }
const ROLES: Access["role"][] = ["admin", "manager", "viewer"];

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as Partial<Pick<Access, "role" | "active">> & { actor?: string };
  if (payload.role && !ROLES.includes(payload.role)) return NextResponse.json({ message: "El rol seleccionado no es válido." }, { status: 400 });
  if (payload.active !== undefined && typeof payload.active !== "boolean") return NextResponse.json({ message: "El estado seleccionado no es válido." }, { status: 400 });
  try {
    const access = mockUpdateAccess(id, { role: payload.role, active: payload.active });
    if (!access) return NextResponse.json({ message: "Usuario no encontrado." }, { status: 404 });
    mockAddLog(payload.actor?.trim() || "Administrador", payload.role ? `Actualizó el rol de ${access.fullName}` : `${access.active ? "Activó" : "Desactivó"} a ${access.fullName}`, "Control de acceso");
    return NextResponse.json({ access });
  } catch (error) {
    mockAddLog(payload.actor?.trim() || "Administrador", "Intentó modificar al último administrador activo", "Control de acceso", "warning");
    return NextResponse.json({ message: error instanceof Error ? error.message : "No fue posible actualizar el acceso." }, { status: 409 });
  }
}
