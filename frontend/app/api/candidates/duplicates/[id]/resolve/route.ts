import { NextRequest, NextResponse } from "next/server";
import { mockResolveDuplicate } from "@/lib/mocks/candidates";

type RouteContext = { params: Promise<{ id: string }> };

export async function POST(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await req.json()) as {
    resolution: "merged" | "linked" | "separate";
    primaryCandidateId?: string;
  };
  if (!['merged', 'linked', 'separate'].includes(payload.resolution)) {
    return NextResponse.json({ message: "La resolución no es válida." }, { status: 400 });
  }
  const duplicate = mockResolveDuplicate(id, payload.resolution, payload.primaryCandidateId);
  if (!duplicate) return NextResponse.json({ message: "El caso no existe." }, { status: 404 });
  return NextResponse.json({ duplicate });
}
