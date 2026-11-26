import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendRelativeDeclaration, toRelativeDeclaration } from "@/lib/backend/resume-sections";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { RelativeDeclarationPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };
function invalidId(id: string) { return !/^\d+$/.test(id); }
function optionalYear(value: string) { return value.trim() ? Number(value) : null; }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/relative-declarations`), { headers: { Accept: "application/json" }, cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible consultar las declaraciones familiares.") }, { status: response.status });
    const relativeDeclarations = (body as BackendRelativeDeclaration[]).map(toRelativeDeclaration);
    return NextResponse.json({ relativeDeclarations, total: relativeDeclarations.length });
  } catch (error) {
    console.error(`No fue posible consultar las declaraciones de la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const payload = (await request.json()) as RelativeDeclarationPayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/relative-declarations`), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ ...payload, entryYear: optionalYear(payload.entryYear) }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible registrar la declaración familiar.") }, { status: response.status });
    return NextResponse.json({ relativeDeclaration: toRelativeDeclaration(body as BackendRelativeDeclaration) }, { status: 201 });
  } catch (error) {
    console.error(`No fue posible registrar una declaración en la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
