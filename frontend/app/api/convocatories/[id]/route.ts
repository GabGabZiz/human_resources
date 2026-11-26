import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import {
  BackendCall,
  toBackendCallPayload,
  toFrontendConvocatory,
} from "@/lib/backend/convocatories";
import {
  backendErrorMessage,
  backendUrl,
  readBackendBody,
} from "@/lib/backend/client";
import { ConvocatoryPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };

function invalidIdResponse(id: string): NextResponse | null {
  if (/^\d+$/.test(id)) return null;
  return NextResponse.json(
    { message: "El identificador de la convocatoria no es válido." },
    { status: 400 },
  );
}

async function fetchBackendCall(id: string): Promise<{
  response: Response;
  body: unknown;
}> {
  const response = await authenticatedBackendFetch(backendUrl(`/api/calls/${encodeURIComponent(id)}`),
    { headers: { Accept: "application/json" }, cache: "no-store" },
  );
  return { response, body: await readBackendBody(response) };
}

function backendFailure(body: unknown, status: number, fallback: string) {
  return NextResponse.json(
    {
      message: backendErrorMessage(
        body,
        status === 404 ? "La convocatoria no existe." : fallback,
      ),
    },
    { status },
  );
}

function connectionFailure() {
  return NextResponse.json(
    { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
    { status: 502 },
  );
}

export async function GET(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const invalidId = invalidIdResponse(id);
  if (invalidId) return invalidId;

  try {
    const { response, body } = await fetchBackendCall(id);
    if (!response.ok) {
      return backendFailure(body, response.status, "No fue posible consultar la convocatoria.");
    }
    return NextResponse.json(
      { convocatory: toFrontendConvocatory(body as BackendCall) },
      { status: 200 },
    );
  } catch (error) {
    console.error(`No fue posible consultar la convocatoria ${id}.`, error);
    return connectionFailure();
  }
}

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const invalidId = invalidIdResponse(id);
  if (invalidId) return invalidId;

  try {
    const updates = (await request.json()) as Partial<ConvocatoryPayload>;
    const currentResult = await fetchBackendCall(id);
    if (!currentResult.response.ok) {
      return backendFailure(
        currentResult.body,
        currentResult.response.status,
        "No fue posible consultar la convocatoria antes de actualizarla.",
      );
    }

    const current = toFrontendConvocatory(currentResult.body as BackendCall);
    const payload = toBackendCallPayload({
      title: updates.title ?? current.title,
      description: updates.description ?? current.description,
      requirements: updates.requirements ?? current.requirements,
      unit: updates.unit ?? current.unit,
      publicationDate: updates.publicationDate ?? current.publicationDate,
      deadline: updates.deadline ?? current.deadline,
      status: updates.status ?? current.status,
      callCode: updates.callCode ?? current.callCode,
      subjectCode: updates.subjectCode ?? current.subjectCode,
      subjectName: updates.subjectName ?? current.subjectName,
      minimumProfessionalExperienceMonths:
        updates.minimumProfessionalExperienceMonths ?? current.minimumProfessionalExperienceMonths,
      minimumTeachingExperienceMonths:
        updates.minimumTeachingExperienceMonths ?? current.minimumTeachingExperienceMonths,
      higherEducationDiplomaRequired:
        updates.higherEducationDiplomaRequired ?? current.higherEducationDiplomaRequired,
      cvFormatVersion: updates.cvFormatVersion ?? current.cvFormatVersion,
      subjectPlanFormatVersion:
        updates.subjectPlanFormatVersion ?? current.subjectPlanFormatVersion,
      academicRequirements: updates.academicRequirements ?? current.academicRequirements,
      documentRequirements: updates.documentRequirements ?? current.documentRequirements,
      departmentId: updates.departmentId ?? current.departmentId,
      subjectId: updates.subjectId ?? current.subjectId,
    });
    const response = await authenticatedBackendFetch(backendUrl(`/api/calls/${encodeURIComponent(id)}`),
      {
        method: "PUT",
        headers: {
          Accept: "application/json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);

    if (!response.ok) {
      return backendFailure(body, response.status, "No fue posible actualizar la convocatoria.");
    }
    return NextResponse.json(
      { convocatory: toFrontendConvocatory(body as BackendCall) },
      { status: 200 },
    );
  } catch (error) {
    console.error(`No fue posible actualizar la convocatoria ${id}.`, error);
    return connectionFailure();
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  const invalidId = invalidIdResponse(id);
  if (invalidId) return invalidId;

  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/calls/${encodeURIComponent(id)}`),
      {
        method: "DELETE",
        headers: { Accept: "application/json" },
        cache: "no-store",
      },
    );
    const body = await readBackendBody(response);

    if (!response.ok) {
      return backendFailure(
        body,
        response.status,
        response.status === 409
          ? "No se puede eliminar la convocatoria porque tiene postulaciones o ternas relacionadas."
          : "No fue posible eliminar la convocatoria.",
      );
    }
    return NextResponse.json({ success: true }, { status: 200 });
  } catch (error) {
    console.error(`No fue posible eliminar la convocatoria ${id}.`, error);
    return connectionFailure();
  }
}
