import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendPage } from "@/lib/backend/candidates";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendResume, toCandidateResume } from "@/lib/backend/resumes";

export async function GET(request: NextRequest) {
  const params = new URLSearchParams(request.nextUrl.searchParams);
  if (!params.has("size")) params.set("size", "100");
  if (!params.has("sort")) params.set("sort", "txDate,desc");
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/search?${params.toString()}`), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar las hojas de vida.") },
        { status: response.status },
      );
    }
    const page = body as BackendPage<BackendResume>;
    return NextResponse.json({
      resumes: page.content.map(toCandidateResume),
      total: page.page.totalElements,
    });
  } catch (error) {
    console.error("No fue posible consultar hojas de vida.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
