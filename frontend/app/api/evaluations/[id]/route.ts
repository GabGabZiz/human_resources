import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendCandidateEvaluation, toCandidateEvaluation } from "@/lib/backend/evaluations";
import { CandidateEvaluation } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  try {
    const payload = (await request.json()) as Partial<Pick<
      CandidateEvaluation,
      "scores" | "comment" | "evaluator" | "status"
    >>;
    if (!payload.scores || !payload.status) {
      return NextResponse.json(
        { message: "Las calificaciones y el estado son obligatorios." },
        { status: 400 },
      );
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/evaluations/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({
        scores: payload.scores,
        comment: payload.comment?.trim() || null,
        evaluator: payload.evaluator?.trim() || null,
        status: payload.status,
      }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible guardar la evaluación.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ evaluation: toCandidateEvaluation(body as BackendCandidateEvaluation) });
  } catch (error) {
    console.error("No fue posible guardar la evaluación.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
