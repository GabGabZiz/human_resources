import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendTrio, toFrontendTrio } from "@/lib/backend/trios";
import { Trio } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  return proxyTrio(id);
}

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  try {
    const payload = (await request.json()) as Partial<Pick<Trio, "name" | "justification" | "status">>;
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({
        name: payload.name,
        comments: payload.justification,
        status: payload.status,
      }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible actualizar la terna.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ trio: toFrontendTrio(body as BackendTrio) });
  } catch (error) {
    console.error("No fue posible actualizar la terna.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}`), {
      method: "DELETE",
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible eliminar la terna.") },
        { status: response.status },
      );
    }
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error("No fue posible eliminar la terna.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

async function proxyTrio(id: string) {
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}`), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar la terna.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ trio: toFrontendTrio(body as BackendTrio) });
  } catch (error) {
    console.error("No fue posible consultar la terna.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
