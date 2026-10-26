import { NextRequest, NextResponse } from "next/server";
import { mockTransitionPostulation } from "@/lib/mocks/postulations";
import { PostulationStage } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }
const STAGES: PostulationStage[] = ["reception", "review", "evaluation", "shortlist", "decision"];

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { stage?: PostulationStage; author?: string; comment?: string };
  if (!payload.stage || !STAGES.includes(payload.stage)) {
    return NextResponse.json({ message: "La etapa seleccionada no es válida." }, { status: 400 });
  }
  try {
    const postulation = mockTransitionPostulation(id, payload.stage, payload.author?.trim() || "Usuario", payload.comment);
    if (!postulation) return NextResponse.json({ message: "Postulación no encontrada." }, { status: 404 });
    return NextResponse.json({ postulation });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : "Transición no válida." }, { status: 400 });
  }
}
