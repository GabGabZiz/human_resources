import { NextRequest, NextResponse } from "next/server";
import { mockCreatePostulation } from "@/lib/mocks/postulations";
import { PostulationImportRow } from "@/types";

export async function POST(req: NextRequest) {
  const body = (await req.json()) as { rows?: PostulationImportRow[] };
  const rows = body.rows ?? [];
  if (rows.length === 0) {
    return NextResponse.json(
      { message: "No existen filas válidas para importar." },
      { status: 400 },
    );
  }

  const postulations = rows.map((row) =>
    mockCreatePostulation({
      candidateName: row.candidateName,
      convocatoryTitle: row.convocatoryTitle,
      status: "pending",
    }),
  );
  return NextResponse.json(
    { imported: postulations.length, postulations },
    { status: 201 },
  );
}
