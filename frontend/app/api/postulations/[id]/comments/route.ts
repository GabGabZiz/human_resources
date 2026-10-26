import { NextRequest, NextResponse } from "next/server";
import { mockAddPostulationComment } from "@/lib/mocks/postulations";

interface RouteContext { params: Promise<{ id: string }> }

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { author?: string; comment?: string };
  if (!payload.comment?.trim()) return NextResponse.json({ message: "Escribe un comentario." }, { status: 400 });
  const postulation = mockAddPostulationComment(id, payload.author?.trim() || "Usuario", payload.comment.trim());
  if (!postulation) return NextResponse.json({ message: "Postulación no encontrada." }, { status: 404 });
  return NextResponse.json({ postulation }, { status: 201 });
}
