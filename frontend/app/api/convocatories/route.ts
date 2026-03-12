import { NextResponse } from "next/server";
import { mockGetConvocatories } from "@/lib/mocks/convocatories";

export async function GET() {
  const result = mockGetConvocatories();
  return NextResponse.json(result, { status: 200 });
}
