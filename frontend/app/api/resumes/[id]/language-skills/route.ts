import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendLanguageSkill,
  toLanguageSkill,
} from "@/lib/backend/resume-sections";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { LanguageSkillPayload } from "@/types";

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
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/language-skills`),
      { headers: { Accept: "application/json" }, cache: "no-store" },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar los idiomas.") },
        { status: response.status },
      );
    }
    const languageSkills = (body as BackendLanguageSkill[]).map(toLanguageSkill);
    return NextResponse.json({ languageSkills, total: languageSkills.length });
  } catch (error) {
    console.error(`No fue posible consultar idiomas de la hoja ${id}.`, error);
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
    const payload = (await request.json()) as LanguageSkillPayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/resumes/${encodeURIComponent(id)}/language-skills`),
      {
        method: "POST",
        headers: { Accept: "application/json", "Content-Type": "application/json" },
        body: JSON.stringify(payload),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible registrar el idioma.") },
        { status: response.status },
      );
    }
    return NextResponse.json(
      { languageSkill: toLanguageSkill(body as BackendLanguageSkill) },
      { status: 201 },
    );
  } catch (error) {
    console.error(`No fue posible registrar un idioma en la hoja ${id}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}
