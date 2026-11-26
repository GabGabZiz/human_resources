import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendProfessionalExperience,
  toProfessionalExperience,
} from "@/lib/backend/resume-sections";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { formatDateForApi, InvalidDateFormatError } from "@/lib/dates";
import { ProfessionalExperiencePayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

function invalidId(id: string) {
  return !/^\d+$/.test(id);
}

function optionalDate(value: string): string | null {
  return value.trim() ? formatDateForApi(value) : null;
}

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/professional-experiences`),
      { headers: { Accept: "application/json" }, cache: "no-store" },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar la experiencia profesional.") },
        { status: response.status },
      );
    }
    const professionalExperiences = (body as BackendProfessionalExperience[])
      .map(toProfessionalExperience);
    return NextResponse.json({ professionalExperiences, total: professionalExperiences.length });
  } catch (error) {
    console.error(`No fue posible consultar la experiencia profesional de la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) {
    return NextResponse.json({ message: "La hoja de vida no es válida." }, { status: 400 });
  }
  try {
    const payload = (await request.json()) as ProfessionalExperiencePayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/professional-experiences`),
      {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify({
          ...payload,
          professionalStartDate: optionalDate(payload.professionalStartDate),
          startDate: formatDateForApi(payload.startDate),
          endDate: optionalDate(payload.endDate),
        }),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible registrar la experiencia profesional.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      { professionalExperience: toProfessionalExperience(body as BackendProfessionalExperience) },
      { status: 201 },
    );
  } catch (error) {
    if (error instanceof InvalidDateFormatError) {
      return NextResponse.json({ message: error.message }, { status: 400 });
    }
    console.error(`No fue posible registrar experiencia profesional en la hoja ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
