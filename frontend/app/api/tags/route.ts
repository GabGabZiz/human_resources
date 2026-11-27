import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendTag, toFrontendTag } from "@/lib/backend/postulations";

export async function GET() {
  try {
    const response = await authenticatedBackendFetch(backendUrl("/api/tags"), { headers: { Accept: "application/json" }, cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible consultar las etiquetas.") }, { status: response.status });
    return NextResponse.json({ tags: (body as BackendTag[]).map(toFrontendTag) });
  } catch (error) {
    console.error("No fue posible consultar etiquetas.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function POST(request: NextRequest) {
  try {
    const payload = (await request.json()) as { name?: string; description?: string; colorHex?: string };
    if (!payload.name?.trim()) return NextResponse.json({ message: "El nombre es obligatorio." }, { status: 400 });
    const response = await authenticatedBackendFetch(backendUrl("/api/tags"), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({ name: payload.name.trim(), description: payload.description?.trim() || null, colorHex: payload.colorHex || "#6D28D9" }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible crear la etiqueta.") }, { status: response.status });
    return NextResponse.json({ tag: toFrontendTag(body as BackendTag) }, { status: 201 });
  } catch (error) {
    console.error("No fue posible crear la etiqueta.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
