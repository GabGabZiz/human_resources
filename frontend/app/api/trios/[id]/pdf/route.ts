import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) {
    return NextResponse.json({ message: "El identificador de la terna no es válido." }, { status: 400 });
  }
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}/pdf`), {
      headers: { Accept: "application/pdf" },
      cache: "no-store",
    });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible generar el PDF de la terna.") },
        { status: response.status },
      );
    }
    const document = await response.arrayBuffer();
    return new NextResponse(document, {
      status: 200,
      headers: {
        "Content-Type": "application/pdf",
        "Content-Disposition": response.headers.get("content-disposition") ?? `attachment; filename="terna-${id}.pdf"`,
        "Content-Length": String(document.byteLength),
      },
    });
  } catch (error) {
    console.error(`No fue posible descargar la terna ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
