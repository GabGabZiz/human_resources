import { NextRequest, NextResponse } from "next/server";
import { mockGetRolePreview } from "@/lib/mocks/access";
import { Access } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }
const ROLES: Access["role"][] = ["admin", "manager", "viewer"];

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { role?: Access["role"] };
  if (!payload.role || !ROLES.includes(payload.role)) return NextResponse.json({ message: "Selecciona un rol válido." }, { status: 400 });
  const preview = mockGetRolePreview(id, payload.role);
  if (!preview) return NextResponse.json({ message: "Usuario no encontrado." }, { status: 404 });
  return NextResponse.json({ preview });
}
