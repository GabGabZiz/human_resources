import { NextRequest, NextResponse } from "next/server";
import { mockSignUp } from "@/lib/mocks/auth";
import { SignUpPayload } from "@/types";

export async function POST(req: NextRequest) {
  const body: SignUpPayload = await req.json();
  const result = mockSignUp(body);
  return NextResponse.json(result, { status: 201 });
}
