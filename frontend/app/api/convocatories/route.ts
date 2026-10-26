import { NextRequest, NextResponse } from "next/server";
import {
  mockCreateConvocatory,
  mockGetConvocatories,
} from "@/lib/mocks/convocatories";
import { ConvocatoryPayload } from "@/types";

export async function GET() {
  const result = mockGetConvocatories();
  return NextResponse.json(result, { status: 200 });
}

export async function POST(req: NextRequest) {
  const payload = (await req.json()) as ConvocatoryPayload;
  if (
    !payload.title?.trim() ||
    !payload.description?.trim() ||
    !payload.requirements?.trim() ||
    !payload.deadline ||
    !payload.unit?.trim()
  ) {
    return NextResponse.json(
      { message: "Completa todos los campos obligatorios." },
      { status: 400 },
    );
  }

  const convocatory = mockCreateConvocatory(payload);
  return NextResponse.json({ convocatory }, { status: 201 });
}
