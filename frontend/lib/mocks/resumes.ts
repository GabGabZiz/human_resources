import { Resume, ResumesResponse, UploadResponse } from "@/types";

// Seeded resume list — mirrors the mockup table rows
export const MOCK_RESUMES: Resume[] = [
  {
    id: "res-001",
    candidateName: "Emilia Celia Prado Nuñez",
    fileName: "CV_Emilia_Prado.pdf",
    uploadDate: "2024-08-15",
    status: "reviewed",
  },
  {
    id: "res-002",
    candidateName: "Gabriela Zulema Britta Zizold Sem.",
    fileName: "Curriculum_Gabriela_Zizold.pdf",
    uploadDate: "2024-08-18",
    status: "approved",
  },
  {
    id: "res-003",
    candidateName: "Juan Carlos López Martínez",
    fileName: "CV_Juan_Lopez.docx",
    uploadDate: "2024-08-20",
    status: "pending",
  },
  {
    id: "res-004",
    candidateName: "María Elena García Flores",
    fileName: "Resume_Maria_Garcia.pdf",
    uploadDate: "2024-08-22",
    status: "rejected",
  },
];

export function mockGetResumes(): ResumesResponse {
  return {
    resumes: MOCK_RESUMES,
    total: MOCK_RESUMES.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
