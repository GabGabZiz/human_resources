import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendTrio, toFrontendTrio } from "@/lib/backend/trios";
import { TrioPayload } from "@/types";

export async function GET() {
  try {
    const response = await authenticatedBackendFetch(backendUrl("/api/trios"), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar las ternas.") },
        { status: response.status },
      );
    }
    const trios = (body as BackendTrio[]).map(toFrontendTrio);
    return NextResponse.json({ trios, total: trios.length });
  } catch (error) {
    console.error("No fue posible consultar las ternas en el backend.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest) {
  try {
    const payload = (await request.json()) as TrioPayload;
    if (!/^\d+$/.test(payload.callId) || !payload.name?.trim()) {
      return NextResponse.json(
        { message: "El nombre y la convocatoria son obligatorios." },
        { status: 400 },
      );
    }
    if (payload.members.length !== 3 || new Set(payload.members.map((member) => member.postulationId)).size !== 3) {
      return NextResponse.json(
        { message: "La terna debe contener exactamente tres candidatos diferentes." },
        { status: 400 },
      );
    }
    if (payload.members.some((member) => !member.justification.trim())) {
      return NextResponse.json(
        { message: "Cada integrante debe tener una justificación." },
        { status: 400 },
      );
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/calls/${encodeURIComponent(payload.callId)}/trios`),
      {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({
          name: payload.name.trim(),
          status: payload.status,
          createdBy: payload.createdBy.trim() || "Usuario",
          members: payload.members.map((member) => ({
            postulationId: Number(member.postulationId),
            justification: member.justification.trim(),
          })),
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible crear la terna.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      { trio: toFrontendTrio(body as BackendTrio) },
      { status: 201 },
    );
  } catch (error) {
    console.error("No fue posible crear la terna.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
