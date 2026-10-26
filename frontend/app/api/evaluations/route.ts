import { NextRequest, NextResponse } from "next/server";
import { mockGetEvaluations } from "@/lib/mocks/evaluations";

export async function GET(request: NextRequest) {
  const convocatory = request.nextUrl.searchParams.get("convocatory") ?? undefined;
  return NextResponse.json(mockGetEvaluations(convocatory));
}
