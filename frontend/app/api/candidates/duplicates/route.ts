import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendCandidateDuplicateCase, toCandidateDuplicateCase } from "@/lib/backend/duplicates";

export async function GET(request: NextRequest) {
  const query = new URLSearchParams();
  const candidateId = request.nextUrl.searchParams.get("candidateId");
  if (candidateId) query.set("candidateId", candidateId);
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/duplicates${query.size ? `?${query}` : ""}`), { cache: "no-store" });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible detectar candidatos duplicados.") }, { status: response.status });
    const duplicates = (body as BackendCandidateDuplicateCase[]).map(toCandidateDuplicateCase);
    return NextResponse.json({ duplicates, total: duplicates.length });
  } catch {
    return NextResponse.json({ message: "No fue posible conectar con el backend de candidatos." }, { status: 503 });
  }
}
