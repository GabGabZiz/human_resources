import { NextResponse } from "next/server";
import { mockGetPostulations } from "@/lib/mocks/postulations";

export async function GET() {
  const result = mockGetPostulations();
  return NextResponse.json(result, { status: 200 });
}
