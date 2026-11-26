import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendStateTransition } from "@/lib/backend/postulations";
import { PostulationState } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }

const STATES: PostulationState[] = [
  "received", "in_review", "observed", "preselected",
  "in_trio", "approved", "rejected", "closed",
];

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El identificador no es válido." }, { status: 400 });
  try {
    const payload = (await request.json()) as { state?: PostulationState; motive?: string };
    if (!payload.state || !STATES.includes(payload.state)) {
      return NextResponse.json({ message: "El estado seleccionado no es válido." }, { status: 400 });
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}/transitions`), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ state: payload.state, motive: payload.motive?.trim() || null }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible cambiar el estado.") }, { status: response.status });
    return NextResponse.json({ transition: body as BackendStateTransition }, { status: 201 });
  } catch (error) {
    console.error(`No fue posible cambiar el estado de la postulación ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
