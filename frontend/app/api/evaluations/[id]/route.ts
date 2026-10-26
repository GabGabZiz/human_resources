import { NextRequest, NextResponse } from "next/server";
import { EVALUATION_CRITERIA, mockGetEvaluations, mockUpdateEvaluation } from "@/lib/mocks/evaluations";
import { CandidateEvaluation } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as Partial<Pick<CandidateEvaluation, "scores" | "comment" | "evaluator" | "status">>;
  if (payload.scores) {
    const invalid = EVALUATION_CRITERIA.some((criterion) => {
      const score = payload.scores?.[criterion.id];
      return typeof score !== "number" || score < 0 || score > 100;
    });
    if (invalid) return NextResponse.json({ message: "Todas las calificaciones deben estar entre 0 y 100." }, { status: 400 });
  }
  if (payload.status && !["draft", "completed"].includes(payload.status)) {
    return NextResponse.json({ message: "El estado de evaluación no es válido." }, { status: 400 });
  }
  const updated = mockUpdateEvaluation(id, payload);
  if (!updated) return NextResponse.json({ message: "Evaluación no encontrada." }, { status: 404 });
  const evaluation = mockGetEvaluations().evaluations.find((item) => item.id === id);
  return NextResponse.json({ evaluation });
}
