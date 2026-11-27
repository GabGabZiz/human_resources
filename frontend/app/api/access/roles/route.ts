import { NextResponse } from "next/server";
import { ROLE_DEFINITIONS } from "@/lib/mocks/access";

export async function GET() {
  return NextResponse.json({ roles: ROLE_DEFINITIONS });
}
