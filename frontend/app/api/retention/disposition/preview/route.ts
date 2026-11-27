import { NextRequest, NextResponse } from "next/server";
import { mockPreviewDisposition } from "@/lib/mocks/retention";

export async function POST(request: NextRequest) {
  const payload = (await request.json()) as { candidateIds?: string[] };
  if (!Array.isArray(payload.candidateIds) || payload.candidateIds.length === 0) {
    return NextResponse.json({ message: "Selecciona al menos un expediente para revisar." }, { status: 400 });
  }
  const preview = mockPreviewDisposition(payload.candidateIds);
  if (preview.total === 0) return NextResponse.json({ message: "Los expedientes seleccionados ya no están disponibles." }, { status: 409 });
  return NextResponse.json({ preview });
}
