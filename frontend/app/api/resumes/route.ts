import { NextResponse } from "next/server";
import { mockGetResumes } from "@/lib/mocks/resumes";

export async function GET() {
  const result = mockGetResumes();
  return NextResponse.json(result, { status: 200 });
}
