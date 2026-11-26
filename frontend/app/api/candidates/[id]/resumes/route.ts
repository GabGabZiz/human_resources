import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendResume, toCandidateResume } from "@/lib/backend/resumes";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { CandidateResumePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;

  if (!/^\d+$/.test(id)) {
    return NextResponse.json(
      { message: "El identificador del candidato no es válido." },
      { status: 400 },
    );
  }

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}/resumes`),
      {
        headers: { Accept: "application/json" },
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);

    if (!response.ok) {
      return NextResponse.json(
        {
          message: backendErrorMessage(
            body,
            response.status === 404
              ? "El candidato no existe."
              : "No fue posible consultar las hojas de vida.",
          ),
        },
        { status: response.status },
      );
    }

    const resumes = (body as BackendResume[]).map(toCandidateResume);
    return NextResponse.json(
      { resumes, total: resumes.length },
      { status: 200 },
    );
  } catch (error) {
    console.error(`No fue posible consultar las hojas de vida de ${id}.`, error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;

  if (!/^\d+$/.test(id)) {
    return NextResponse.json(
      { message: "El identificador del candidato no es válido." },
      { status: 400 },
    );
  }

  try {
    const payload = (await request.json()) as CandidateResumePayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}/resumes`),
      {
        method: "POST",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          ...payload,
          date: formatDateForApi(payload.date),
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);

    if (!response.ok) {
      return NextResponse.json(
        {
          message: backendErrorMessage(
            body,
            response.status === 404
              ? "El candidato no existe."
              : "No fue posible crear la hoja de vida.",
          ),
        },
        { status: response.status },
      );
    }

    return NextResponse.json(
      { resume: toCandidateResume(body as BackendResume) },
      { status: 201 },
    );
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error(`No fue posible crear la hoja de vida de ${id}.`, error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}
