import { NextRequest, NextResponse } from "next/server";
import { mockGetLog } from "@/lib/mocks/logs";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const log = mockGetLog(id);
  if (!log) return NextResponse.json({ message: "Evento de auditoría no encontrado." }, { status: 404 });
  return NextResponse.json({ log });
}
