import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendWorkReference, toWorkReference } from "@/lib/backend/resume-sections";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { WorkReferencePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };
function invalidId(id: string) { return !/^\d+$/.test(id); }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/work-references`), { headers: { Accept: "application/json" }, cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible consultar las referencias laborales.") }, { status: response.status });
    const workReferences = (body as BackendWorkReference[]).map(toWorkReference);
    return NextResponse.json({ workReferences, total: workReferences.length });
  } catch (error) {
    console.error(`No fue posible consultar las referencias de la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const payload = (await request.json()) as WorkReferencePayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/work-references`), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible registrar la referencia laboral.") }, { status: response.status });
    return NextResponse.json({ workReference: toWorkReference(body as BackendWorkReference) }, { status: 201 });
  } catch (error) {
    console.error(`No fue posible registrar una referencia en la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
