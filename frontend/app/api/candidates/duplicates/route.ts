import { NextResponse } from "next/server";
import { mockGetDuplicateCases } from "@/lib/mocks/candidates";

export async function GET() {
  const duplicates = mockGetDuplicateCases();
  return NextResponse.json({ duplicates, total: duplicates.length });
}
