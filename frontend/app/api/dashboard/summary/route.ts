import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendDashboardResponse, toDashboardResponse } from "@/lib/backend/dashboard";

export async function GET(request: NextRequest) {
  const callId = request.nextUrl.searchParams.get("convocatory");
  const period = request.nextUrl.searchParams.get("period") ?? "90";
  if (!['30', '90', 'all'].includes(period)) return NextResponse.json({ message: "El periodo seleccionado no es válido." }, { status: 400 });
  if (callId && !/^\d+$/.test(callId)) return NextResponse.json({ message: "La convocatoria seleccionada no es válida." }, { status: 400 });
  try {
    const query = new URLSearchParams({ period });
    if (callId) query.set("callId", callId);
    const response = await authenticatedBackendFetch(backendUrl(`/api/reports/dashboard/summary?${query.toString()}`), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar el dashboard.") },
        { status: response.status },
      );
    }
    return NextResponse.json(toDashboardResponse(body as BackendDashboardResponse));
  } catch (error) {
    console.error("No fue posible consultar el dashboard en el backend.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
