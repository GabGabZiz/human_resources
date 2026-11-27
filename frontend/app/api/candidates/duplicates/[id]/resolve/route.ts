import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendCandidateDuplicateCase, toCandidateDuplicateCase } from "@/lib/backend/duplicates";

type RouteContext = { params: Promise<{ id: string }> };

export async function POST(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await req.json()) as {
    resolution: "merged" | "linked" | "separate";
    primaryCandidateId?: string;
    resolvedBy?: string;
  };
  if (!['merged', 'linked', 'separate'].includes(payload.resolution)) {
    return NextResponse.json({ message: "La resolución no es válida." }, { status: 400 });
  }
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/candidates/duplicates/${encodeURIComponent(id)}/resolve`), {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible resolver el caso.") }, { status: response.status });
    return NextResponse.json({ duplicate: toCandidateDuplicateCase(body as BackendCandidateDuplicateCase) });
  } catch {
    return NextResponse.json({ message: "No fue posible conectar con el backend de candidatos." }, { status: 503 });
  }
}
