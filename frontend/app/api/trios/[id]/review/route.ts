import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendTrio, toFrontendTrio } from "@/lib/backend/trios";

interface RouteContext { params: Promise<{ id: string }> }

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  try {
    const payload = (await request.json()) as { decision?: "approved" | "observed"; author?: string; comment?: string };
    if (!payload.decision || !["approved", "observed"].includes(payload.decision)) {
      return NextResponse.json({ message: "Selecciona una decisión válida." }, { status: 400 });
    }
    if (payload.decision === "observed" && !payload.comment?.trim()) {
      return NextResponse.json({ message: "La observación es obligatoria para solicitar ajustes." }, { status: 400 });
    }
    if (payload.comment?.trim()) {
      const observationResponse = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}/observations`), {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({ author: payload.author?.trim() || "Usuario", text: payload.comment.trim() }),
        cache: "no-store",
      });
      const observationBody = await readBackendBody(observationResponse);
      if (!observationResponse.ok) {
        return NextResponse.json(
          { message: backendErrorMessage(observationBody, "No fue posible registrar el comentario.") },
          { status: observationResponse.status },
        );
      }
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ status: payload.decision }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible registrar la decisión.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ trio: toFrontendTrio(body as BackendTrio) });
  } catch (error) {
    console.error("No fue posible revisar la terna.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
