import { Trio, TriosResponse, UploadResponse } from "@/types";

// Seeded trios list — mirrors a table of grouped members
export const MOCK_TRIOS: Trio[] = [
  {
    id: "trio-001",
    name: "Trio Alpha",
    memberOne: "Emilia Prado",
    memberTwo: "Gabriela Zizold",
    memberThree: "Juan Lopez",
    status: "active",
  },
  {
    id: "trio-002",
    name: "Trio Beta",
    memberOne: "Maria Garcia",
    memberTwo: "Carlos Diaz",
    memberThree: "Ana Rojas",
    status: "active",
  },
  {
    id: "trio-003",
    name: "Trio Gamma",
    memberOne: "Luis Perez",
    memberTwo: "Sofia Romero",
    memberThree: "Diego Molina",
    status: "inactive",
  },
  {
    id: "trio-004",
    name: "Trio Delta",
    memberOne: "Paola Vargas",
    memberTwo: "Rene Salazar",
    memberThree: "Nadia Gutierrez",
    status: "active",
  },
];

export function mockGetTrios(): TriosResponse {
  return {
    trios: MOCK_TRIOS,
    total: MOCK_TRIOS.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
