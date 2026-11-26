import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { authorizedHeaders } from "@/lib/backend/session";

export async function POST(request: NextRequest) {
  try {
    const payload = (await request.json()) as Record<string, unknown>;
    delete payload.actor;
    const response = await fetch(backendUrl("/api/audit-events/export"), {
      method: "POST",
      headers: authorizedHeaders(request, { Accept: "text/csv", "Content-Type": "application/json" }),
      body: JSON.stringify(payload),
      cache: "no-store",
    });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible exportar la auditoría.") },
        { status: response.status },
      );
    }
    return new NextResponse(await response.arrayBuffer(), {
      status: 200,
      headers: {
        "Content-Type": response.headers.get("Content-Type") ?? "text/csv; charset=utf-8",
        "Content-Disposition": `attachment; filename="auditoria-${new Date().toISOString().slice(0, 10)}.csv"`,
      },
    });
  } catch (error) {
    console.error("No fue posible exportar la auditoría.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
