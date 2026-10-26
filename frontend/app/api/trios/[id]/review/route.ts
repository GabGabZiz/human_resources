import { NextRequest, NextResponse } from "next/server";
import { mockReviewTrio } from "@/lib/mocks/trios";

interface RouteContext { params: Promise<{ id: string }> }

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await request.json()) as { decision?: "approved" | "observed"; author?: string; comment?: string };
  if (!payload.decision || !["approved", "observed"].includes(payload.decision)) return NextResponse.json({ message: "Selecciona una decisión válida." }, { status: 400 });
  if (payload.decision === "observed" && !payload.comment?.trim()) return NextResponse.json({ message: "La observación es obligatoria para solicitar ajustes." }, { status: 400 });
  try {
    const trio = mockReviewTrio(id, payload.decision, payload.author?.trim() || "Usuario", payload.comment ?? "");
    if (!trio) return NextResponse.json({ message: "Terna no encontrada." }, { status: 404 });
    return NextResponse.json({ trio });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : "No fue posible registrar la decisión." }, { status: 400 });
  }
}
