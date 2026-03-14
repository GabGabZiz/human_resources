import { Access, AccessResponse, UploadResponse } from "@/types";

// Seeded access list — mirrors a role administration table
export const MOCK_ACCESS: Access[] = [
  {
    id: "acc-001",
    fullName: "Gabriela Zulema Britta Zizold",
    email: "gabriela.zizold@ucb.edu.bo",
    role: "admin",
    active: true,
    lastAccess: "2026-03-13T08:45:00.000Z",
  },
  {
    id: "acc-002",
    fullName: "Emilia Celia Prado Nunez",
    email: "emilia.prado@ucb.edu.bo",
    role: "manager",
    active: true,
    lastAccess: "2026-03-13T09:12:00.000Z",
  },
  {
    id: "acc-003",
    fullName: "Juan Carlos Lopez Martinez",
    email: "juan.lopez@ucb.edu.bo",
    role: "viewer",
    active: false,
    lastAccess: "2026-03-11T17:35:00.000Z",
  },
  {
    id: "acc-004",
    fullName: "Maria Elena Garcia Flores",
    email: "maria.garcia@ucb.edu.bo",
    role: "manager",
    active: true,
    lastAccess: "2026-03-12T14:05:00.000Z",
  },
];

export function mockGetAccess(): AccessResponse {
  return {
    access: MOCK_ACCESS,
    total: MOCK_ACCESS.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
