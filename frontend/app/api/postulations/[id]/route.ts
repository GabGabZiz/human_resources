import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import {
  BackendPostulation,
  BackendPostulationTag,
  BackendStateTransition,
  toFrontendPostulation,
} from "@/lib/backend/postulations";

interface RouteContext { params: Promise<{ id: string }> }

async function loadPostulation(id: string) {
  const [postulationResponse, transitionsResponse, tagsResponse] = await Promise.all([
    authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}`), { headers: { Accept: "application/json" }, cache: "no-store" }),
    authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}/transitions`), { headers: { Accept: "application/json" }, cache: "no-store" }),
    authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}/tags`), { headers: { Accept: "application/json" }, cache: "no-store" }),
  ]);
  const [postulationBody, transitionsBody, tagsBody] = await Promise.all([
    readBackendBody(postulationResponse),
    readBackendBody(transitionsResponse),
    readBackendBody(tagsResponse),
  ]);
  if (!postulationResponse.ok) {
    return { error: backendErrorMessage(postulationBody, "No fue posible consultar la postulación."), status: postulationResponse.status };
  }
  if (!transitionsResponse.ok || !tagsResponse.ok) {
    const failedBody = !transitionsResponse.ok ? transitionsBody : tagsBody;
    const status = !transitionsResponse.ok ? transitionsResponse.status : tagsResponse.status;
    return { error: backendErrorMessage(failedBody, "No fue posible cargar el historial completo."), status };
  }
  return {
    postulation: toFrontendPostulation(
      postulationBody as BackendPostulation,
      transitionsBody as BackendStateTransition[],
      tagsBody as BackendPostulationTag[],
    ),
  };
}

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El identificador no es válido." }, { status: 400 });
  try {
    const result = await loadPostulation(id);
    if ("error" in result) return NextResponse.json({ message: result.error }, { status: result.status });
    return NextResponse.json({ postulation: result.postulation });
  } catch (error) {
    console.error(`No fue posible consultar la postulación ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El identificador no es válido." }, { status: 400 });
  try {
    const payload = (await request.json()) as { rulesScore?: number | null; observations?: string };
    const response = await authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ rulesScore: payload.rulesScore ?? null, observations: payload.observations?.trim() || null }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible actualizar la postulación.") }, { status: response.status });
    const result = await loadPostulation(id);
    if ("error" in result) return NextResponse.json({ message: result.error }, { status: result.status });
    return NextResponse.json({ postulation: result.postulation });
  } catch (error) {
    console.error(`No fue posible actualizar la postulación ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El identificador no es válido." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}`), { method: "DELETE", cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible eliminar la postulación.") }, { status: response.status });
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar la postulación ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
