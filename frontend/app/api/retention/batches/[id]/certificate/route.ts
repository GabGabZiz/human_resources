import { NextRequest, NextResponse } from "next/server";
import { mockGetDispositionBatch } from "@/lib/mocks/retention";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const batch = mockGetDispositionBatch(id);
  if (!batch) return NextResponse.json({ message: "Acta de disposición no encontrada." }, { status: 404 });
  const rows = [
    ["Acta", batch.certificateId],
    ["Modo", batch.mode === "simulation" ? "Simulación" : "Ejecución"],
    ["Fecha de corte", batch.createdAt],
    ["Responsable", batch.requestedBy],
    ["Total", batch.total],
    ["Procesados o preparados", batch.succeeded],
    ["Excluidos", batch.excluded],
    ["Fallidos", batch.failed],
    [],
    ["Referencia", "Resultado", "Detalle"],
    ...batch.results.map((result) => [result.reference, result.outcome, result.message]),
  ];
  const csv = rows.map((row) => row.map((value) => `"${String(value ?? "").replaceAll('"', '""')}"`).join(",")).join("\r\n");
  return new NextResponse(`\uFEFF${csv}`, { headers: { "Content-Type": "text/csv; charset=utf-8", "Content-Disposition": `attachment; filename="${batch.certificateId}.csv"` } });
}
