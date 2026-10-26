import { NextRequest, NextResponse } from "next/server";
import { mockAddTrioObservation } from "@/lib/mocks/trios";

interface RouteContext { params: Promise<{ id: string }> }

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { author?: string; text?: string };
  if (!payload.text?.trim()) return NextResponse.json({ message: "Escribe una observación." }, { status: 400 });
  const observation = mockAddTrioObservation(id, payload.author?.trim() || "Usuario", payload.text.trim());
  if (!observation) return NextResponse.json({ message: "Terna no encontrada." }, { status: 404 });
  return NextResponse.json({ observation }, { status: 201 });
}
