import { NextRequest, NextResponse } from "next/server";
import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendCandidateDocument, toCandidateDocument } from "@/lib/backend/candidate-documents";

type RouteContext = { params: Promise<{ id: string }> };

export async function POST(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El candidato no es válido." }, { status: 400 });
  try {
    const contentType = req.headers.get("content-type");
    if (!contentType?.toLowerCase().startsWith("multipart/form-data;")) {
      return NextResponse.json({ message: "La carga de documentos no tiene un formato válido." }, { status: 415 });
    }

    // Keep the original multipart boundary and stream intact. Parsing the whole
    // request with req.formData() and rebuilding it caused Node/Undici to buffer
    // every PDF before contacting Spring, which could reset the browser request
    // when several support documents were selected at once.
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}/documents`), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": contentType },
      body: req.body,
      duplex: "half",
      cache: "no-store",
    } as RequestInit & { duplex: "half" });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json({ message: backendErrorMessage(body, "No fue posible adjuntar los documentos.") }, { status: response.status });
    }
    return NextResponse.json({ documents: (body as BackendCandidateDocument[]).map(toCandidateDocument) }, { status: 201 });
  } catch (error) {
    console.error(`No fue posible adjuntar documentos al candidato ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function GET(_req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: "El candidato no es válido." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/${encodeURIComponent(id)}/documents`), { headers: { Accept: "application/json" }, cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json({ message: backendErrorMessage(body, "No fue posible consultar los documentos.") }, { status: response.status });
    }
    return NextResponse.json({ documents: (body as BackendCandidateDocument[]).map(toCandidateDocument) });
  } catch (error) {
    console.error(`No fue posible consultar documentos del candidato ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
