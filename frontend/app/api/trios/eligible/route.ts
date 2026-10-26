import { NextRequest, NextResponse } from "next/server";
import { mockGetEligibleCandidates } from "@/lib/mocks/trios";

export async function GET(request: NextRequest) {
  const convocatory = request.nextUrl.searchParams.get("convocatory") ?? undefined;
  const candidates = mockGetEligibleCandidates(convocatory);
  return NextResponse.json({ candidates, total: candidates.length });
}
