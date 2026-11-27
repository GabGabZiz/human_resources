import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

type RouteContext = { params: Promise<{ id: string }> };

function invalidId(id: string) {
  return /^\d+$/.test(id) ? null : NextResponse.json(
    { message: "El identificador de la asignatura no es válido." },
    { status: 400 },
  );
}

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const invalid = invalidId(id);
  if (invalid) return invalid;
  try {
    const payload = await request.json();
    const response = await authenticatedBackendFetch(backendUrl(`/api/call-catalogs/subjects/${id}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible actualizar la asignatura.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ subject: body }, { status: 200 });
  } catch (error) {
    console.error(`No fue posible actualizar la asignatura ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const invalid = invalidId(id);
  if (invalid) return invalid;
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/call-catalogs/subjects/${id}`), {
      method: "DELETE",
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible eliminar la asignatura.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ success: true }, { status: 200 });
  } catch (error) {
    console.error(`No fue posible eliminar la asignatura ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
