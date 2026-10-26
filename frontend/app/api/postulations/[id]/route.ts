import { NextRequest, NextResponse } from "next/server";
import { mockGetPostulation, mockUpdatePostulation } from "@/lib/mocks/postulations";
import { Postulation } from "@/types";

interface RouteContext {
  params: Promise<{ id: string }>;
}

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const postulation = mockGetPostulation(id);
  if (!postulation) return NextResponse.json({ message: "Postulación no encontrada." }, { status: 404 });
  return NextResponse.json({ postulation });
}

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as Partial<Pick<Postulation, "assignedTo" | "tags" | "requirements" | "status">> & { author?: string };
  const { author, ...updates } = payload;
  const postulation = mockUpdatePostulation(id, updates, author);
  if (!postulation) return NextResponse.json({ message: "Postulación no encontrada." }, { status: 404 });
  return NextResponse.json({ postulation });
}
