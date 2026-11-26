import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

interface RouteContext { params: Promise<{ id: string }> }

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { tagId?: string };
  if (!/^\d+$/.test(id) || !payload.tagId || !/^\d+$/.test(payload.tagId)) {
    return NextResponse.json({ message: "La postulación y la etiqueta deben ser válidas." }, { status: 400 });
  }
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/postulations/${encodeURIComponent(id)}/tags/${encodeURIComponent(payload.tagId)}`), { method: "POST", headers: { Accept: "application/json" }, cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible asignar la etiqueta.") }, { status: response.status });
    return NextResponse.json({ assignment: body }, { status: 201 });
  } catch (error) {
    console.error(`No fue posible asignar una etiqueta a ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
