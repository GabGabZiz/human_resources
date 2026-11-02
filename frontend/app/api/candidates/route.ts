import { NextRequest, NextResponse } from "next/server";
import {
  BackendCandidate,
  BackendPage,
  toCandidatesResponse,
} from "@/lib/backend/candidates";
import { backendUrl, readBackendBody } from "@/lib/backend/client";

export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams.toString();
  const path = query ? `/api/candidates?${query}` : "/api/candidates";

  try {
    const response = await fetch(backendUrl(path), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);

    if (!response.ok) {
      return NextResponse.json(
        body ?? { message: "El backend rechazó la solicitud." },
        { status: response.status },
      );
    }

    const result = toCandidatesResponse(
      body as BackendPage<BackendCandidate>,
    );
    return NextResponse.json(result, { status: 200 });
  } catch (error) {
    console.error("No fue posible consultar candidatos en el backend.", error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}
