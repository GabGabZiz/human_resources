import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendRelativeDeclaration, toRelativeDeclaration } from "@/lib/backend/resume-sections";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { RelativeDeclarationPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };
function invalidId(id: string) { return !/^\d+$/.test(id); }
function optionalYear(value: string) { return value.trim() ? Number(value) : null; }

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La declaración no es válida." }, { status: 400 });
  try {
    const payload = (await request.json()) as RelativeDeclarationPayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/relative-declarations/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ ...payload, entryYear: optionalYear(payload.entryYear) }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible actualizar la declaración familiar.") }, { status: response.status });
    return NextResponse.json({ relativeDeclaration: toRelativeDeclaration(body as BackendRelativeDeclaration) });
  } catch (error) {
    console.error(`No fue posible actualizar la declaración ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La declaración no es válida." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/relative-declarations/${encodeURIComponent(id)}`), { method: "DELETE", cache: "no-store" });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json({ message: backendErrorMessage(body, "No fue posible eliminar la declaración familiar.") }, { status: response.status });
    }
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar la declaración ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
