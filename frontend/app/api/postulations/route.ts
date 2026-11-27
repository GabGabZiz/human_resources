import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendPage } from "@/lib/backend/candidates";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import {
  BackendPostulation,
  toFrontendPostulation,
  toPostulationsResponse,
} from "@/lib/backend/postulations";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { PostulationPayload } from "@/types";

export async function GET(request: NextRequest) {
  const params = new URLSearchParams(request.nextUrl.searchParams);
  if (!params.has("size")) params.set("size", "100");
  if (!params.has("sort")) params.set("sort", "registerDate,desc");

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/postulations/search?${params.toString()}`),
      { headers: { Accept: "application/json" }, cache: "no-store" },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar las postulaciones.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      toPostulationsResponse(body as BackendPage<BackendPostulation>),
      { status: 200 },
    );
  } catch (error) {
    console.error("No fue posible consultar postulaciones en el backend.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest) {
  try {
    const payload = (await request.json()) as PostulationPayload;
    if (!/^\d+$/.test(payload.callId) || !/^\d+$/.test(payload.resumeId)) {
      return NextResponse.json(
        { message: "La convocatoria y la hoja de vida son obligatorias." },
        { status: 400 },
      );
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/calls/${encodeURIComponent(payload.callId)}/postulations`),
      {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({
          resumeId: Number(payload.resumeId),
          receptionDate: formatDateForApi(payload.receptionDate),
          observations: payload.observations?.trim() || null,
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible registrar la postulación.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      { postulation: toFrontendPostulation(body as BackendPostulation) },
      { status: 201 },
    );
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error("No fue posible crear la postulación.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
