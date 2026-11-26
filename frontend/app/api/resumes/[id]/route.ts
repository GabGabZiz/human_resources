import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendResume, toCandidateResume } from "@/lib/backend/resumes";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { CandidateResumePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };
function invalidId(id: string) { return !/^\d+$/.test(id); }

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const payload = (await request.json()) as CandidateResumePayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ ...payload, date: formatDateForApi(payload.date) }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible actualizar la hoja de vida.") }, { status: response.status });
    return NextResponse.json({ resume: toCandidateResume(body as BackendResume) });
  } catch (error) {
    if (error instanceof InvalidDateFormatError) return NextResponse.json({ message: error.message }, { status: 400 });
    console.error(`No fue posible actualizar la hoja de vida ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}`), {
      method: "DELETE",
      cache: "no-store",
    });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json({
        message: backendErrorMessage(
          body,
          response.status === 409
            ? "No se puede eliminar una hoja de vida con información curricular relacionada."
            : "No fue posible eliminar la hoja de vida.",
        ),
      }, { status: response.status });
    }
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar la hoja de vida ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
