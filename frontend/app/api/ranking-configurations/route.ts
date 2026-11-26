import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { RankingConfiguration, TrioProfileArea } from "@/types";

type BackendConfiguration = {
  id: number;
  name: string;
  version: number;
  description: string | null;
  active: boolean;
  createdBy: string;
  createdAt: string;
  supersedesId: number | null;
  strengthThreshold: number;
  weaknessThreshold: number;
  minimumCompliancePercentage: number;
  criteria: Array<{ id: number; area: TrioProfileArea; label: string; weight: number }>;
};

function toFrontend(value: BackendConfiguration): RankingConfiguration {
  return {
    id: String(value.id),
    name: value.name,
    version: value.version,
    description: value.description ?? undefined,
    active: value.active,
    createdBy: value.createdBy,
    createdAt: value.createdAt,
    supersedesId: value.supersedesId === null ? undefined : String(value.supersedesId),
    strengthThreshold: Number(value.strengthThreshold),
    weaknessThreshold: Number(value.weaknessThreshold),
    minimumCompliancePercentage: Number(value.minimumCompliancePercentage),
    criteria: value.criteria.map((criterion) => ({
      id: String(criterion.id),
      area: criterion.area,
      label: criterion.label,
      weight: Number(criterion.weight),
    })),
  };
}

export async function GET() {
  try {
    const response = await authenticatedBackendFetch(backendUrl("/api/ranking-configurations"), {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible consultar las configuraciones.") },
        { status: response.status },
      );
    }
    const configurations = (body as BackendConfiguration[]).map(toFrontend);
    return NextResponse.json({ configurations, total: configurations.length });
  } catch (error) {
    console.error("No fue posible consultar las configuraciones de ranking.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}

export async function POST(request: NextRequest) {
  try {
    const payload = await request.json() as {
      name?: string;
      description?: string;
      createdBy?: string;
      strengthThreshold?: number;
      weaknessThreshold?: number;
      minimumCompliancePercentage?: number;
      criteria?: Array<{ area: TrioProfileArea; weight: number }>;
    };
    if (!payload.name?.trim() || !payload.criteria?.length) {
      return NextResponse.json({ message: "El nombre y los criterios son obligatorios." }, { status: 400 });
    }
    const response = await authenticatedBackendFetch(backendUrl("/api/ranking-configurations"), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({
        name: payload.name.trim(),
        description: payload.description?.trim() || null,
        createdBy: payload.createdBy?.trim() || "Usuario",
        strengthThreshold: payload.strengthThreshold,
        weaknessThreshold: payload.weaknessThreshold,
        minimumCompliancePercentage: payload.minimumCompliancePercentage,
        criteria: payload.criteria,
      }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible guardar la configuración.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ configuration: toFrontend(body as BackendConfiguration) }, { status: 201 });
  } catch (error) {
    console.error("No fue posible guardar la configuración de ranking.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
