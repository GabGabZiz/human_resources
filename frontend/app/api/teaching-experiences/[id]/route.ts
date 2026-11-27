import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendTeachingExperience, toTeachingExperience } from "@/lib/backend/resume-sections";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { TeachingExperiencePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

function invalidId(id: string) { return !/^\d+$/.test(id); }
function optionalDate(value: string) { return value.trim() ? formatDateForApi(value) : null; }

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La experiencia no es válida." }, { status: 400 });
  try {
    const payload = (await request.json()) as TeachingExperiencePayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/teaching-experiences/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ ...payload, teachingStartDate: optionalDate(payload.teachingStartDate), ucbTeachingStartDate: optionalDate(payload.ucbTeachingStartDate), startDate: formatDateForApi(payload.startDate), endDate: optionalDate(payload.endDate) }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible actualizar la experiencia docente.") }, { status: response.status });
    return NextResponse.json({ teachingExperience: toTeachingExperience(body as BackendTeachingExperience) });
  } catch (error) {
    if (error instanceof InvalidDateFormatError) return NextResponse.json({ message: error.message }, { status: 400 });
    console.error(`No fue posible actualizar la experiencia docente ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La experiencia no es válida." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/teaching-experiences/${encodeURIComponent(id)}`), { method: "DELETE", cache: "no-store" });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json({ message: backendErrorMessage(body, "No fue posible eliminar la experiencia docente.") }, { status: response.status });
    }
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar la experiencia docente ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
