import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendCurrentJob,
  toCurrentJob,
} from "@/lib/backend/resume-sections";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { CurrentJobPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

function invalidId(id: string) {
  return !/^\d+$/.test(id);
}

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/current-job`),
      { headers: { Accept: "application/json" }, cache: "no-store" },
    );
    if (response.status === 404) {
      return NextResponse.json({ currentJob: null });
    }
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar el trabajo actual.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ currentJob: toCurrentJob(body as BackendCurrentJob) });
  } catch (error) {
    console.error(`No fue posible consultar el trabajo actual de la hoja ${id}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}

async function save(request: NextRequest, context: RouteContext, method: "POST" | "PUT") {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }

  try {
    const payload = (await request.json()) as CurrentJobPayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/current-job`),
      {
        method,
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({
          ...payload,
          incorporationDate: formatDateForApi(payload.incorporationDate),
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible guardar el trabajo actual.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      { currentJob: toCurrentJob(body as BackendCurrentJob) },
      { status: method === "POST" ? 201 : 200 },
    );
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error(`No fue posible guardar el trabajo actual de la hoja ${id}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  return save(request, context, "POST");
}

export async function PUT(request: NextRequest, context: RouteContext) {
  return save(request, context, "PUT");
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/current-job`),
      { method: "DELETE", cache: "no-store" },
    );
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible eliminar el trabajo actual.") },
        { status: response.status },
      );
    }
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar el trabajo actual de la hoja ${id}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}
