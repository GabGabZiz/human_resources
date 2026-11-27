import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendTrioPreview, toFrontendTrioPreview } from "@/lib/backend/trios";
type PreviewPayload = {
  callId: string;
  postulationIds: string[];
};

export async function POST(request: NextRequest) {
  try {
    const payload = (await request.json()) as PreviewPayload;
    if (!/^\d+$/.test(payload.callId) || payload.postulationIds.length === 0) {
      return NextResponse.json({ candidates: [], total: 0 });
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/calls/${encodeURIComponent(payload.callId)}/trios/preview`),
      {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({
          postulationIds: payload.postulationIds.map(Number),
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible calcular el cumplimiento de requisitos.") },
        { status: response.status },
      );
    }
    const candidates = (body as BackendTrioPreview[]).map(toFrontendTrioPreview);
    return NextResponse.json({ candidates, total: candidates.length });
  } catch (error) {
    console.error("No fue posible calcular el cumplimiento de requisitos de la terna.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
