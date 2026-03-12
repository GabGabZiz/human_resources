import { Postulation, PostulationsResponse, UploadResponse } from "@/types";

// Seeded postulation list — mirrors the mockup table rows
export const MOCK_POSTULATIONS: Postulation[] = [
  {
    id: "post-001",
    candidateName: "Emilia Celia Prado Nuñez",
    convocatoryTitle: "Convocatoria para Desarrollador Frontend",
    applicationDate: "2024-08-15",
    status: "in_review",
  },
  {
    id: "post-002",
    candidateName: "Gabriela Zulema Britta Zizold Sem.",
    convocatoryTitle: "Convocatoria para Analista de Datos",
    applicationDate: "2024-08-18",
    status: "approved",
  },
  {
    id: "post-003",
    candidateName: "Juan Carlos López Martínez",
    convocatoryTitle: "Convocatoria para Desarrollador Frontend",
    applicationDate: "2024-08-20",
    status: "pending",
  },
  {
    id: "post-004",
    candidateName: "María Elena García Flores",
    convocatoryTitle: "Convocatoria para Gerente de Proyectos",
    applicationDate: "2024-08-22",
    status: "rejected",
  },
  {
    id: "post-005",
    candidateName: "Carlos Roberto Díaz Ruiz",
    convocatoryTitle: "Convocatoria para Analista de Datos",
    applicationDate: "2024-08-25",
    status: "in_review",
  },
];

export function mockGetPostulations(): PostulationsResponse {
  return {
    postulations: MOCK_POSTULATIONS,
    total: MOCK_POSTULATIONS.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
