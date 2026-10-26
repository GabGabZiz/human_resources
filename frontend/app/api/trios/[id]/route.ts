import { NextRequest, NextResponse } from "next/server";
import { mockGetTrio, mockUpdateTrio } from "@/lib/mocks/trios";
import { Trio } from "@/types";

interface RouteContext { params: Promise<{ id: string }> }

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const trio = mockGetTrio(id);
  if (!trio) return NextResponse.json({ message: "Terna no encontrada." }, { status: 404 });
  return NextResponse.json({ trio });
}

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as Partial<Pick<Trio, "name" | "justification" | "status">>;
  if (payload.status && !["draft", "submitted", "approved", "observed"].includes(payload.status)) {
    return NextResponse.json({ message: "El estado de la terna no es válido." }, { status: 400 });
  }
  const trio = mockUpdateTrio(id, payload);
  if (!trio) return NextResponse.json({ message: "Terna no encontrada." }, { status: 404 });
  return NextResponse.json({ trio });
}
