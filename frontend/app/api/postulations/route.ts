import { NextRequest, NextResponse } from "next/server";
import {
  mockCreatePostulation,
  mockGetPostulations,
} from "@/lib/mocks/postulations";
import { PostulationPayload } from "@/types";

export async function GET() {
  const result = mockGetPostulations();
  return NextResponse.json(result, { status: 200 });
}

export async function POST(req: NextRequest) {
  const payload = (await req.json()) as PostulationPayload;
  if (!payload.candidateName?.trim() || !payload.convocatoryTitle?.trim()) {
    return NextResponse.json(
      { message: "El candidato y la convocatoria son obligatorios." },
      { status: 400 },
    );
  }
  const postulation = mockCreatePostulation({
    ...payload,
    candidateName: payload.candidateName.trim(),
    convocatoryTitle: payload.convocatoryTitle.trim(),
  });
  return NextResponse.json({ postulation }, { status: 201 });
}
