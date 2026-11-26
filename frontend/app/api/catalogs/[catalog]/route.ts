import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

type RouteContext = { params: Promise<{ catalog: string }> };
type BackendCatalogOption = { id: number; title: string };

const ALLOWED_CATALOGS = new Set([
  "publication-types",
  "audit-types",
  "distinction-classes",
  "distinction-types",
]);

export async function GET(_request: NextRequest, context: RouteContext) {
  const { catalog } = await context.params;
  if (!ALLOWED_CATALOGS.has(catalog)) {
    return NextResponse.json({ message: "El catálogo solicitado no es válido." }, { status: 400 });
  }
  try {
    const response = await authenticatedBackendFetch(backendUrl(`/api/catalogs/${encodeURIComponent(catalog)}`), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) return NextResponse.json({ message: backendErrorMessage(body, "No fue posible consultar el catálogo.") }, { status: response.status });
    const options = (body as BackendCatalogOption[]).map((item) => ({
      id: String(item.id),
      title: item.title,
    }));
    return NextResponse.json({ options });
  } catch (error) {
    console.error(`No fue posible consultar el catálogo ${catalog}.`, error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
