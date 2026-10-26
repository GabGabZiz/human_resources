import { NextRequest, NextResponse } from "next/server";
import { mockAddCandidateDocument } from "@/lib/mocks/candidates";
import { CandidateDocument } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

export async function POST(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await req.json()) as Pick<CandidateDocument, "name" | "type">;
  if (!payload.name || !payload.type) return NextResponse.json({ message: "El nombre y tipo de documento son obligatorios." }, { status: 400 });
  const document = mockAddCandidateDocument(id, payload);
  if (!document) return NextResponse.json({ message: "El candidato no existe." }, { status: 404 });
  return NextResponse.json({ document }, { status: 201 });
}
