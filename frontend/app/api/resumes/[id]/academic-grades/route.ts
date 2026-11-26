import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendAcademicGrade,
  toAcademicGrade,
} from "@/lib/backend/resume-sections";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { AcademicGradePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

function invalidId(id: string) {
  return !/^\d+$/.test(id);
}

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/academic-grades`),
      { headers: { Accept: "application/json" }, cache: "no-store" },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar la formación académica.") },
        { status: response.status },
      );
    }
    const academicGrades = (body as BackendAcademicGrade[]).map(toAcademicGrade);
    return NextResponse.json({ academicGrades, total: academicGrades.length });
  } catch (error) {
    console.error(`No fue posible consultar la formación de la hoja ${id}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }

  try {
    const payload = (await request.json()) as AcademicGradePayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/academic-grades`),
      {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({
          ...payload,
          graduationDate: formatDateForApi(payload.graduationDate),
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible registrar la formación académica.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      { academicGrade: toAcademicGrade(body as BackendAcademicGrade) },
      { status: 201 },
    );
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error(`No fue posible registrar formación en la hoja ${id}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}
