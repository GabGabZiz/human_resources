import { NextRequest, NextResponse } from "next/server";
import { BackendAuditEvent, toAuditLog } from "@/lib/backend/audit";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders } from "@/lib/backend/session";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  try {
    const response = await fetch(backendUrl(`/api/audit-events/${encodeURIComponent(id)}`), {
      headers: authorizedHeaders(request, { Accept: "application/json" }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "Evento de auditoría no encontrado.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ log: toAuditLog(body as BackendAuditEvent) });
  } catch (error) {
    console.error("No fue posible cargar el detalle de auditoría.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
