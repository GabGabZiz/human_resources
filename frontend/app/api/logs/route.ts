import { NextRequest, NextResponse } from "next/server";
import { BackendAuditEventsResponse, toAuditLogsResponse } from "@/lib/backend/audit";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders } from "@/lib/backend/session";

export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams.toString();
  try {
    const response = await fetch(backendUrl(`/api/audit-events${query ? `?${query}` : ""}`), {
      headers: authorizedHeaders(request, { Accept: "application/json" }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible cargar los eventos de auditoría.") },
        { status: response.status },
      );
    }
    return NextResponse.json(toAuditLogsResponse(body as BackendAuditEventsResponse));
  } catch (error) {
    console.error("No fue posible consultar la auditoría en el backend.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
