import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendEvaluationsResponse, toEvaluationsResponse } from "@/lib/backend/evaluations";

export async function GET() {
  try {
    const response = await authenticatedBackendFetch(backendUrl("/api/evaluations"), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar las evaluaciones.") },
        { status: response.status },
      );
    }
    return NextResponse.json(toEvaluationsResponse(body as BackendEvaluationsResponse));
  } catch (error) {
    console.error("No fue posible consultar las evaluaciones en el backend.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
