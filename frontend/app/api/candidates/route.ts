import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendCandidate,
  BackendPage,
  toBackendCandidatePayload,
  toFrontendCandidate,
  toCandidatesResponse,
} from "@/lib/backend/candidates";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { InvalidDateFormatError } from "@/lib/dates";
import { CandidateUpdatePayload } from "@/types";

export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams.toString();
  const path = query
    ? `/api/candidates/search?${query}`
    : "/api/candidates/search";

  try {
    const response = await authenticatedBackendFetch(backendUrl(path), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);

    if (!response.ok) {
      return NextResponse.json(
        {
          message: backendErrorMessage(
            body,
            "El backend rechazó la solicitud.",
          ),
        },
        { status: response.status },
      );
    }

    const result = toCandidatesResponse(
      body as BackendPage<BackendCandidate>,
    );
    return NextResponse.json(result, { status: 200 });
  } catch (error) {
    console.error("No fue posible consultar candidatos en el backend.", error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest) {
  try {
    const payload = toBackendCandidatePayload(
      (await request.json()) as CandidateUpdatePayload,
    );
    const response = await authenticatedBackendFetch(backendUrl("/api/candidates"), {
      method: "POST",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
      cache: "no-store",
    });
    const body = await readBackendBody(response);

    if (!response.ok) {
      return NextResponse.json(
        {
          message: backendErrorMessage(
            body,
            "No fue posible crear el candidato.",
          ),
        },
        { status: response.status },
      );
    }

    const candidate = toFrontendCandidate(body as BackendCandidate);
    return NextResponse.json({ candidate }, { status: 201 });
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error("No fue posible crear el candidato.", error);
    return NextResponse.json(
      {
        message:
          "No fue posible conectar con el backend. Verifica que Spring Boot esté activo.",
      },
      { status: 502 },
    );
  }
}
