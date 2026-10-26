import { NextRequest, NextResponse } from "next/server";
import {
  mockDeleteConvocatory,
  mockGetConvocatory,
  mockUpdateConvocatory,
} from "@/lib/mocks/convocatories";
import { ConvocatoryPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

export async function GET(_req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const convocatory = mockGetConvocatory(id);
  if (!convocatory) {
    return NextResponse.json(
      { message: "La convocatoria no existe." },
      { status: 404 },
    );
  }
  return NextResponse.json({ convocatory });
}

export async function PUT(req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const payload = (await req.json()) as Partial<ConvocatoryPayload>;
  const convocatory = mockUpdateConvocatory(id, payload);
  if (!convocatory) {
    return NextResponse.json(
      { message: "La convocatoria no existe." },
      { status: 404 },
    );
  }
  return NextResponse.json({ convocatory });
}

export async function DELETE(_req: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (!mockDeleteConvocatory(id)) {
    return NextResponse.json(
      { message: "La convocatoria no existe." },
      { status: 404 },
    );
  }
  return NextResponse.json({ success: true });
}
