import { NextRequest, NextResponse } from "next/server";
import { mockCreateTrio, mockGetEligibleCandidates, mockGetTrios } from "@/lib/mocks/trios";
import { TrioPayload } from "@/types";

export async function GET() {
  const result = mockGetTrios();
  return NextResponse.json(result, { status: 200 });
}

export async function POST(request: NextRequest) {
  const payload = (await request.json()) as TrioPayload;
  if (!payload.name?.trim() || !payload.convocatoryTitle?.trim() || !payload.justification?.trim()) {
    return NextResponse.json({ message: "El nombre, la convocatoria y la justificación son obligatorios." }, { status: 400 });
  }
  if (!Array.isArray(payload.evaluationIds) || payload.evaluationIds.length !== 3 || new Set(payload.evaluationIds).size !== 3) {
    return NextResponse.json({ message: "La terna debe contener exactamente tres candidatos diferentes." }, { status: 400 });
  }
  const eligible = mockGetEligibleCandidates(payload.convocatoryTitle);
  if (payload.evaluationIds.some((id) => !eligible.some((item) => item.id === id))) {
    return NextResponse.json({ message: "Uno o más candidatos no son elegibles para esta convocatoria." }, { status: 400 });
  }
  const trio = mockCreateTrio({ ...payload, name: payload.name.trim(), justification: payload.justification.trim(), createdBy: payload.createdBy?.trim() || "Usuario" });
  return NextResponse.json({ trio }, { status: 201 });
}
