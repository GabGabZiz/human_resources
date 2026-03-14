import { NextResponse } from "next/server";
import { mockGetAccess } from "@/lib/mocks/access";

export async function GET() {
  const result = mockGetAccess();
  return NextResponse.json(result, { status: 200 });
}
