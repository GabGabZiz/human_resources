import {
  Convocatory,
  ConvocatoryPayload,
  ConvocatoriesResponse,
  UploadResponse,
} from "@/types";

// Seeded convocatory list — mirrors the mockup table rows
export const MOCK_CONVOCATORIES: Convocatory[] = [
  {
    id: "conv-001",
    title: "Convocatoria para Desarrollador Frontend",
    description:
      "Buscamos un desarrollador frontend con experiencia en React y Next.js.",
    requirements:
      "Experiencia mínima de 3 años, conocimientos en TypeScript y CSS.",
    deadline: "2027-01-31",
    unit: "Tecnología",
    status: "open",
    createdAt: "2026-10-02T14:30:00.000Z",
  },
  {
    id: "conv-002",
    title: "Convocatoria para Analista de Datos",
    description:
      "Se requiere un analista de datos con habilidades en Python y SQL.",
    requirements:
      "Experiencia mínima de 2 años, conocimientos en análisis estadístico.",
    deadline: "2026-12-15",
    unit: "Planificación",
    status: "open",
    createdAt: "2026-09-18T09:20:00.000Z",
  },
  {
    id: "conv-003",
    title: "Convocatoria para Gerente de Proyectos",
    description:
      "Estamos buscando un gerente de proyectos con experiencia en metodologías ágiles.",
    requirements:
      "Experiencia mínima de 5 años, certificación PMP o Scrum Master.",
    deadline: "2027-02-28",
    unit: "Administración",
    status: "draft",
    createdAt: "2026-10-20T16:05:00.000Z",
  },
];

export function mockGetConvocatories(): ConvocatoriesResponse {
  return {
    convocatories: MOCK_CONVOCATORIES,
    total: MOCK_CONVOCATORIES.length,
  };
}

export function mockGetConvocatory(id: string): Convocatory | undefined {
  return MOCK_CONVOCATORIES.find((convocatory) => convocatory.id === id);
}

export function mockCreateConvocatory(
  payload: ConvocatoryPayload,
): Convocatory {
  const convocatory: Convocatory = {
    id: `conv-${Date.now()}`,
    ...payload,
    createdAt: new Date().toISOString(),
  };
  MOCK_CONVOCATORIES.unshift(convocatory);
  return convocatory;
}

export function mockUpdateConvocatory(
  id: string,
  payload: Partial<ConvocatoryPayload>,
): Convocatory | undefined {
  const index = MOCK_CONVOCATORIES.findIndex(
    (convocatory) => convocatory.id === id,
  );
  if (index === -1) return undefined;

  MOCK_CONVOCATORIES[index] = {
    ...MOCK_CONVOCATORIES[index],
    ...payload,
  };
  return MOCK_CONVOCATORIES[index];
}

export function mockDeleteConvocatory(id: string): boolean {
  const index = MOCK_CONVOCATORIES.findIndex(
    (convocatory) => convocatory.id === id,
  );
  if (index === -1) return false;
  MOCK_CONVOCATORIES.splice(index, 1);
  return true;
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
