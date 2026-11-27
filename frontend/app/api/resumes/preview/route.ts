import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

const MAX_PDF_SIZE = 10 * 1024 * 1024;

export async function POST(request: NextRequest) {
  try {
    const source = await request.formData();
    const file = source.get("file");
    if (!(file instanceof File) || file.size === 0) {
      return NextResponse.json({ message: "Selecciona un archivo PDF." }, { status: 400 });
    }
    if (
      !file.name.toLowerCase().endsWith(".pdf")
      || (file.type !== "" && file.type !== "application/pdf")
    ) {
      return NextResponse.json({ message: "Solo se permiten archivos PDF." }, { status: 400 });
    }
    if (file.size > MAX_PDF_SIZE) {
      return NextResponse.json({ message: "El PDF no puede superar los 10 MB." }, { status: 413 });
    }

    const body = new FormData();
    body.set("file", file);
    const response = await authenticatedBackendFetch(backendUrl("/api/resumes/import/preview"), {
      method: "POST",
      headers: { Accept: "application/json" },
      body,
      cache: "no-store",
    });
    const data = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(data, "No fue posible analizar la hoja de vida.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ preview: data });
  } catch (error) {
    console.error("No fue posible analizar la hoja de vida.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}

