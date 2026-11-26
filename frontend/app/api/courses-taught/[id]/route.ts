import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { BackendCourseTaught, toCourseTaught } from "@/lib/backend/resume-sections";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { CourseTaughtPayload } from "@/types";

type RouteContext = { params: Promise<{ id: string }> };
function invalidId(id: string) { return !/^\d+$/.test(id); }

export async function PUT(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "El curso no es válido." }, { status: 400 });
  try {
    const payload = (await request.json()) as CourseTaughtPayload;
    const response = await authenticatedBackendFetch(backendUrl(`/api/courses-taught/${encodeURIComponent(id)}`), {
      method: "PUT",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible actualizar el curso dictado.") }, { status: response.status });
    return NextResponse.json({ courseTaught: toCourseTaught(body as BackendCourseTaught) });
  } catch (error) {
    console.error(`No fue posible actualizar el curso ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function DELETE(_request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  if (invalidId(id)) return NextResponse.json({ message: "El curso no es válido." }, { status: 400 });
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/courses-taught/${encodeURIComponent(id)}`), {
      method: "DELETE",
      cache: "no-store",
    });
    if (!response.ok) {
      const body = await readBackendBody(response);
      return NextResponse.json({ message: backendErrorMessage(body, "No fue posible eliminar el curso dictado.") }, { status: response.status });
    }
    return new NextResponse(null, { status: 204 });
  } catch (error) {
    console.error(`No fue posible eliminar el curso ${id}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
