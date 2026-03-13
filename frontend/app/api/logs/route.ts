import { NextResponse } from "next/server";
import { mockGetLogs } from "@/lib/mocks/logs";

export async function GET() {
  const result = mockGetLogs();
  return NextResponse.json(result, { status: 200 });
}
