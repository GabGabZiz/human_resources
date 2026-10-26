import { NextRequest, NextResponse } from "next/server";
import { mockAddLog, mockQueryLogs } from "@/lib/mocks/logs";
import { Log } from "@/types";

export async function POST(request: NextRequest) {
  const payload = (await request.json()) as { search?: string; module?: string; status?: Log["status"] | "all"; from?: string; to?: string; actor?: string };
  const result = mockQueryLogs({ search: payload.search, module: payload.module === "all" ? undefined : payload.module, status: payload.status === "all" ? undefined : payload.status, from: payload.from, to: payload.to });
  const rows = [
    ["ID", "Fecha", "Usuario", "Acción", "Módulo", "Entidad", "Resultado", "Solicitud"],
    ...result.logs.map((log) => [log.id, log.timestamp, log.user, log.action, log.module, log.entity ?? "", log.status, log.requestId ?? ""]),
  ];
  const csv = rows.map((row) => row.map((value) => `"${String(value).replaceAll('"', '""')}"`).join(",")).join("\r\n");
  mockAddLog(payload.actor?.trim() || "Auditor", `Exportó ${result.total} eventos de auditoría`, "Auditoría");
  return new NextResponse(`\uFEFF${csv}`, { headers: { "Content-Type": "text/csv; charset=utf-8", "Content-Disposition": `attachment; filename="auditoria-${new Date().toISOString().slice(0, 10)}.csv"` } });
}
