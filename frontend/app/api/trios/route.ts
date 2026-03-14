import { NextResponse } from "next/server";
import { mockGetTrios } from "@/lib/mocks/trios";

export async function GET() {
  const result = mockGetTrios();
  return NextResponse.json(result, { status: 200 });
}
