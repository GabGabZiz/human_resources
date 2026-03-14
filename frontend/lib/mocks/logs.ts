import { Log, LogsResponse, UploadResponse } from "@/types";

// Seeded logs list — mirrors an audit trail table
export const MOCK_LOGS: Log[] = [
  {
    id: "log-001",
    timestamp: "2026-03-12T08:15:00.000Z",
    user: "Gabriela Z. Zizold",
    action: "Inicio de sesion",
    module: "Autenticacion",
    status: "success",
  },
  {
    id: "log-002",
    timestamp: "2026-03-12T09:02:00.000Z",
    user: "Emilia Prado",
    action: "Creo una convocatoria",
    module: "Convocatorias",
    status: "success",
  },
  {
    id: "log-003",
    timestamp: "2026-03-12T09:30:00.000Z",
    user: "Juan C. Lopez",
    action: "Intento eliminar candidato",
    module: "Candidatos",
    status: "warning",
  },
  {
    id: "log-004",
    timestamp: "2026-03-12T10:11:00.000Z",
    user: "Maria E. Garcia",
    action: "Fallo en subida de archivo",
    module: "Hojas de vida",
    status: "error",
  },
  {
    id: "log-005",
    timestamp: "2026-03-12T10:40:00.000Z",
    user: "Carlos R. Diaz",
    action: "Actualizo estado de postulacion",
    module: "Postulaciones",
    status: "success",
  },
];

export function mockGetLogs(): LogsResponse {
  return {
    logs: MOCK_LOGS,
    total: MOCK_LOGS.length,
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
