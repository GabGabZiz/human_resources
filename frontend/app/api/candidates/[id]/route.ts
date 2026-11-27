import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendCandidate,
  toBackendCandidatePayload,
  toFrontendCandidate,
} from "@/lib/backend/candidates";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { InvalidDateFormatError } from "@/lib/dates";
import { CandidateUpdatePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(_req: NextRequest, context: RouteContext) {
  const { id } = await context.params;

  if (!/^\d+$/.test(id)) {
    return NextResponse.json(
      { message: "El identificador del candidato no es válido." },
      { status: 400 },
    );
  }

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}`),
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
              : "No fue posible consultar el candidato.",
          ),
        },
        { status: response.status },
      );
    }

    const candidate = toFrontendCandidate(body as BackendCandidate);
    return NextResponse.json({ candidate }, { status: 200 });
  } catch (error) {
    console.error(`No fue posible consultar el candidato ${id}.`, error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}

export async function PUT(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;

  if (!/^\d+$/.test(id)) {
    return NextResponse.json(
      { message: "El identificador del candidato no es válido." },
      { status: 400 },
    );
  }

  try {
    const payload = toBackendCandidatePayload(
      (await req.json()) as CandidateUpdatePayload,
    );
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}`),
      {
        method: "PUT",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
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
              : "No fue posible actualizar el candidato.",
          ),
        },
        { status: response.status },
      );
    }

    const candidate = toFrontendCandidate(body as BackendCandidate);
    return NextResponse.json({ candidate }, { status: 200 });
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error(`No fue posible actualizar el candidato ${id}.`, error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}

export async function DELETE(_req: NextRequest, context: RouteContext) {
  const { id } = await context.params;

  if (!/^\d+$/.test(id)) {
    return NextResponse.json(
      { message: "El identificador del candidato no es válido." },
      { status: 400 },
    );
  }

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}`),
      {
        method: "DELETE",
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
              : response.status === 409
                ? "No se puede eliminar el candidato porque tiene información relacionada."
                : "No fue posible eliminar el candidato.",
          ),
        },
        { status: response.status },
      );
    }

    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar el candidato ${id}.`, error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}
