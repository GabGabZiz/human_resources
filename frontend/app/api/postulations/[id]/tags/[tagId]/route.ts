import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

interface RouteContext { params: Promise<{ id: string; tagId: string }> }

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id, tagId } = await context.params;
  if (!/^\d+$/.test(id) || !/^\d+$/.test(tagId)) return NextResponse.json({ message: "Los identificadores no son válidos." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}/tags/${encodeURIComponent(tagId)}`), { method: "DELETE", cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible retirar la etiqueta.") }, { status: response.status });
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible retirar la etiqueta ${tagId} de ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
