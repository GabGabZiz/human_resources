import { NextRequest, NextResponse } from "next/server";
import { mockLogin } from "@/lib/mocks/auth";
import { LoginPayload } from "@/types";

export async function POST(req: NextRequest) {
  const body: LoginPayload = await req.json();
  const result = mockLogin(body);
  return NextResponse.json(result, { status: 200 });
}
