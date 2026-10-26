import { NextRequest, NextResponse } from "next/server";
import { mockGetRetention } from "@/lib/mocks/retention";
import { DispositionCandidate } from "@/types";

export async function GET(request: NextRequest) {
  const status = request.nextUrl.searchParams.get("status") || undefined;
  if (status && !["eligible", "blocked", "processed", "failed"].includes(status)) {
    return NextResponse.json({ message: "El estado de disposición no es válido." }, { status: 400 });
  }
  return NextResponse.json(mockGetRetention({
    search: request.nextUrl.searchParams.get("search") || undefined,
    policyId: request.nextUrl.searchParams.get("policyId") || undefined,
    status: status as DispositionCandidate["status"] | undefined,
  }));
}
