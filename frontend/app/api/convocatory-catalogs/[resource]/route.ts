import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

type RouteContext = { params: Promise<{ resource: string }> };

export async function GET(request: NextRequest, context: RouteContext) {
  const { resource } = await context.params;
  if (resource !== "departments" && resource !== "subjects") {
    return NextResponse.json({ message: "El catálogo solicitado no existe." }, { status: 404 });
  }

  const departmentId = request.nextUrl.searchParams.get("departmentId");
  if (resource === "subjects" && !/^\d+$/.test(departmentId ?? "")) {
    return NextResponse.json(
      { message: "Selecciona un departamento o carrera válido." },
      { status: 400 },
    );
  }

  try {
    const query = resource === "subjects" ? `?departmentId=${encodeURIComponent(departmentId!)}` : "";
    const response = await authenticatedBackendFetch(backendUrl(`/api/call-catalogs/${resource}${query}`), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar el catálogo.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ options: body }, { status: 200 });
  } catch (error) {
    console.error(`No fue posible consultar ${resource}.`, error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend." },
      { status: 502 },
    );
  }
}

export async function POST(request: NextRequest, context: RouteContext) {
  const { resource } = await context.params;
  if (resource !== "subjects") {
    return NextResponse.json({ message: "El catálogo solicitado no permite esta operación." }, { status: 404 });
  }
  try {
    const payload = await request.json();
    const response = await authenticatedBackendFetch(backendUrl("/api/call-catalogs/subjects"), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible crear la asignatura.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ subject: body }, { status: 201 });
  } catch (error) {
    console.error("No fue posible crear la asignatura.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
