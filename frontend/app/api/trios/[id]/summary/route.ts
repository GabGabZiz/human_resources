import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { TrioSummary } from "@/types";

type BackendSummary = Omit<TrioSummary, "trioId" | "members"> & {
  trioId: number;
  members: Array<Omit<TrioSummary["members"][number], "postulationId"> & { postulationId: number }>;
};

export async function GET(_request: NextRequest, context: { params: Promise<{ id: string }> }) {
  try {
    const { id } = await context.params;
    if (!/^\d+$/.test(id)) {
      return NextResponse.json({ message: "El identificador de la terna no es válido." }, { status: 400 });
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}/summary`), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible calcular el resumen de la terna.") },
        { status: response.status },
      );
    }
    const value = body as BackendSummary;
    return NextResponse.json({
      summary: {
        ...value,
        trioId: String(value.trioId),
        members: value.members.map((member) => ({
          ...member,
          postulationId: String(member.postulationId),
        })),
      } satisfies TrioSummary,
    });
  } catch (error) {
    console.error("No fue posible consultar el resumen de la terna.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
