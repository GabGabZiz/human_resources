import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendCall,
  toBackendCallPayload,
  toFrontendConvocatory,
} from "@/lib/backend/convocatories";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { ConvocatoryPayload } from "@/types";

export async function GET() {
  try {
    const response = await authenticatedBackendFetch(backendUrl("/api/calls"), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);

    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "El backend rechazó la consulta de convocatorias.") },
        { status: response.status },
      );
    }

    const convocatories = (body as BackendCall[]).map(toFrontendConvocatory);
    return NextResponse.json(
      { convocatories, total: convocatories.length },
      { status: 200 },
    );
  } catch (error) {
    console.error("No fue posible consultar convocatorias en el backend.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest) {
  try {
    const payload = toBackendCallPayload(
      (await request.json()) as ConvocatoryPayload,
    );
    const response = await authenticatedBackendFetch(backendUrl("/api/calls"), {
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
        { message: backendErrorMessage(body, "No fue posible crear la convocatoria.") },
        { status: response.status },
      );
    }

    return NextResponse.json(
      { convocatory: toFrontendConvocatory(body as BackendCall) },
      { status: 201 },
    );
  } catch (error) {
    console.error("No fue posible crear la convocatoria.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
