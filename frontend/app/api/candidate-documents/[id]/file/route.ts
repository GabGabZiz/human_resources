import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { NextRequest, NextResponse } from "next/server";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El documento no es válido." }, { status: 400 });
  const download = request.nextUrl.searchParams.get("download") === "true";
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidate-documents/${encodeURIComponent(id)}/file?download=${download}`), { cache: "no-store" });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json({ message: backendErrorMessage(body, "No fue posible obtener el documento.") }, { status: response.status });
    }
    const headers = new Headers();
    for (const name of ["content-type", "content-disposition", "content-length"]) {
      const value = response.headers.get(name);
      if (value) headers.set(name, value);
    }
    return new NextResponse(response.body, { status: 200, headers });
  } catch (error) {
    console.error(`No fue posible descargar el documento ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
