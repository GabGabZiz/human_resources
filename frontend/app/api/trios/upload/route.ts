import { NextResponse } from "next/server";
import { mockUploadDocument } from "@/lib/mocks/trios";

export async function POST() {
  const result = mockUploadDocument(null);
  return NextResponse.json(result, { status: 200 });
}
