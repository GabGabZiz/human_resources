import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendAffiliation, toAffiliation } from "@/lib/backend/resume-sections";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { AffiliationPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };
function invalidId(id: string) { return !/^\d+$/.test(id); }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/affiliations`), { headers: { Accept: "application/json" }, cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible consultar las afiliaciones.") }, { status: response.status });
    const affiliations = (body as BackendAffiliation[]).map(toAffiliation);
    return NextResponse.json({ affiliations, total: affiliations.length });
  } catch (error) {
    console.error(`No fue posible consultar las afiliaciones de la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const payload = (await request.json()) as AffiliationPayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/affiliations`), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ ...payload, date: formatDateForApi(payload.date) }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible registrar la afiliación.") }, { status: response.status });
    return NextResponse.json({ affiliation: toAffiliation(body as BackendAffiliation) }, { status: 201 });
  } catch (error) {
    if (error instanceof InvalidDateFormatError) return NextResponse.json({ message: error.message }, { status: 400 });
    console.error(`No fue posible registrar una afiliación en la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
