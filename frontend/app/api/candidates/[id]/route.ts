import { NextRequest, NextResponse } from "next/server";
import { mockGetCandidate, mockUpdateCandidate } from "@/lib/mocks/candidates";
import { Candidate } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(_req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const candidate = mockGetCandidate(id);
  if (!candidate) return NextResponse.json({ message: "El candidato no existe." }, { status: 404 });
  return NextResponse.json({ candidate });
}

export async function PUT(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const updates = (await req.json()) as Partial<Candidate>;
  const candidate = mockUpdateCandidate(id, updates);
  if (!candidate) return NextResponse.json({ message: "El candidato no existe." }, { status: 404 });
  return NextResponse.json({ candidate });
}
