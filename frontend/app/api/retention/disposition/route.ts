import { NextRequest, NextResponse } from "next/server";
import { mockRunDisposition } from "@/lib/mocks/retention";
import { mockAddLog } from "@/lib/mocks/logs";
import { DispositionBatch } from "@/types";

export async function POST(request: NextRequest) {
  const payload = (await request.json()) as { candidateIds?: string[]; mode?: DispositionBatch["mode"]; confirmation?: string; actor?: string };
  if (!Array.isArray(payload.candidateIds) || payload.candidateIds.length === 0) {
    return NextResponse.json({ message: "Selecciona al menos un expediente." }, { status: 400 });
  }
  if (!payload.mode || !["simulation", "execution"].includes(payload.mode)) {
    return NextResponse.json({ message: "Selecciona un modo de disposición válido." }, { status: 400 });
  }
  if (payload.mode === "execution" && payload.confirmation !== "EJECUTAR") {
    return NextResponse.json({ message: "La confirmación reforzada no coincide." }, { status: 400 });
  }
  const actor = payload.actor?.trim() || "Responsable de cumplimiento";
  const batch = mockRunDisposition(payload.candidateIds, payload.mode, actor);
  mockAddLog(actor, `${payload.mode === "simulation" ? "Simuló" : "Ejecutó"} lote de disposición ${batch.certificateId}`, "Retención", batch.failed > 0 ? "warning" : "success");
  return NextResponse.json({ batch }, { status: payload.mode === "execution" ? 201 : 200 });
}
