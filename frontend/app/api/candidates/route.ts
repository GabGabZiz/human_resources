import { NextResponse } from "next/server";
import { mockGetCandidates } from "@/lib/mocks/candidates";

export async function GET() {
  const result = mockGetCandidates();
  return NextResponse.json(result, { status: 200 });
}
