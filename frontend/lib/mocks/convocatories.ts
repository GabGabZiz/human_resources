import { Convocatory, ConvocatoriesResponse, UploadResponse } from "@/types";

// Seeded convocatory list — mirrors the mockup table rows
export const MOCK_CONVOCATORIES: Convocatory[] = [
  {
    id: "conv-001",
    title: "Convocatoria para Desarrollador Frontend",
    description:
      "Buscamos un desarrollador frontend con experiencia en React y Next.js.",
    requirements:
      "Experiencia mínima de 3 años, conocimientos en TypeScript y CSS.",
    deadline: "2024-12-31",
  },
  {
    id: "conv-002",
    title: "Convocatoria para Analista de Datos",
    description:
      "Se requiere un analista de datos con habilidades en Python y SQL.",
    requirements:
      "Experiencia mínima de 2 años, conocimientos en análisis estadístico.",
    deadline: "2024-11-30",
  },
  {
    id: "conv-003",
    title: "Convocatoria para Gerente de Proyectos",
    description:
      "Estamos buscando un gerente de proyectos con experiencia en metodologías ágiles.",
    requirements:
      "Experiencia mínima de 5 años, certificación PMP o Scrum Master.",
    deadline: "2024-10-15",
  },
];

export function mockGetConvocatories(): ConvocatoriesResponse {
  return {
    convocatories: MOCK_CONVOCATORIES,
    total: MOCK_CONVOCATORIES.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
