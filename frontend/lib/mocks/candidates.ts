import { Candidate, CandidatesResponse, UploadResponse } from "@/types";

// Seeded candidate list — mirrors the mockup table rows
export const MOCK_CANDIDATES: Candidate[] = [
  {
    id: "cand-001",
    name: "Emilia Celia Prado Nuñez",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "hello@buzzusborne.com",
  },
  {
    id: "cand-002",
    name: "Gabriela Zulema Britta Zizold Sem.",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "buzzgraphics@gmail.com",
  },
  {
    id: "cand-003",
    name: "Gabriela Zulema Britta Zizold Sem.",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "jina@coolapps.com",
  },
  {
    id: "cand-004",
    name: "Gabriela Zulema Britta Zizold Sem.",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "hello@buzzusborne.com",
  },
];

export function mockGetCandidates(): CandidatesResponse {
  return {
    candidates: MOCK_CANDIDATES,
    total: MOCK_CANDIDATES.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
