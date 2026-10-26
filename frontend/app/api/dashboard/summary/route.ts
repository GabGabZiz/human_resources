import { NextRequest, NextResponse } from "next/server";
import { mockGetDashboard } from "@/lib/mocks/dashboard";

export async function GET(request: NextRequest) {
  const convocatory = request.nextUrl.searchParams.get("convocatory") ?? undefined;
  const period = request.nextUrl.searchParams.get("period") ?? "90";
  if (!['30', '90', 'all'].includes(period)) return NextResponse.json({ message: "El periodo seleccionado no es válido." }, { status: 400 });
  return NextResponse.json(mockGetDashboard(convocatory, period));
}
