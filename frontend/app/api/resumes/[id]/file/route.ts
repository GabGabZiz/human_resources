import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El identificador no es válido." }, { status: 400 });
  const download = request.nextUrl.searchParams.get("download") === "true";
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/file?download=${download}`),
      { headers: { Accept: "application/pdf" }, cache: "no-store" },
    );
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible obtener el archivo PDF.") },
        { status: response.status },
      );
    }
    const headers = new Headers();
    headers.set("Content-Type", "application/pdf");
    const disposition = response.headers.get("content-disposition");
    const length = response.headers.get("content-length");
    if (disposition) headers.set("Content-Disposition", disposition);
    if (length) headers.set("Content-Length", length);
    return new NextResponse(response.body, { status: 200, headers });
  } catch (error) {
    console.error(`No fue posible descargar el PDF de la hoja de vida ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
