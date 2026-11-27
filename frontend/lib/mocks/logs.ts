import { Log, LogsResponse, UploadResponse } from "@/types";

// Seeded logs list — mirrors an audit trail table
export const MOCK_LOGS: Log[] = [
  {
    id: "log-001",
    timestamp: "2026-10-25T08:15:00.000Z",
    user: "Gabriela Z. Zizold",
    action: "Inicio de sesion",
    module: "Autenticacion",
    status: "success",
    entity: "Sesión",
    entityId: "session-9f2a",
    requestId: "req-auth-001",
    ipMasked: "192.168.1.***",
    context: "Autenticación mediante formulario institucional.",
    after: { authenticated: true, role: "admin" },
  },
  {
    id: "log-002",
    timestamp: "2026-10-25T09:02:00.000Z",
    user: "Emilia Prado",
    action: "Creo una convocatoria",
    module: "Convocatorias",
    status: "success",
    entity: "Convocatoria",
    entityId: "conv-001",
    requestId: "req-conv-002",
    ipMasked: "192.168.1.***",
    context: "Creación desde el formulario de convocatorias.",
    after: { title: "Convocatoria para Desarrollador Frontend", status: "open" },
  },
  {
    id: "log-003",
    timestamp: "2026-10-25T09:30:00.000Z",
    user: "Juan C. Lopez",
    action: "Intento eliminar candidato",
    module: "Candidatos",
    status: "warning",
    entity: "Candidato",
    entityId: "cand-003",
    requestId: "req-cand-003",
    ipMasked: "10.20.4.***",
    context: "Operación rechazada por falta de permisos.",
    before: { status: "active" },
  },
  {
    id: "log-004",
    timestamp: "2026-10-24T10:11:00.000Z",
    user: "Maria E. Garcia",
    action: "Fallo en subida de archivo",
    module: "Hojas de vida",
    status: "error",
    entity: "Documento",
    entityId: "doc-upload-004",
    requestId: "req-doc-004",
    ipMasked: "172.16.8.***",
    context: "El archivo excedió el tamaño permitido.",
    after: { stored: false, errorCode: "FILE_TOO_LARGE" },
  },
  {
    id: "log-005",
    timestamp: "2026-10-24T10:40:00.000Z",
    user: "Carlos R. Diaz",
    action: "Actualizo estado de postulacion",
    module: "Postulaciones",
    status: "success",
    entity: "Postulación",
    entityId: "post-005",
    requestId: "req-post-005",
    ipMasked: "192.168.2.***",
    context: "Transición validada por el flujo de selección.",
    before: { stage: "review" },
    after: { stage: "evaluation" },
  },
];

export function mockGetLogs(): LogsResponse {
  return {
    logs: MOCK_LOGS,
    total: MOCK_LOGS.length,
  };
}

export interface LogFilters {
  search?: string;
  module?: string;
  status?: Log["status"];
  from?: string;
  to?: string;
}

export function mockQueryLogs(filters: LogFilters): LogsResponse {
  const term = filters.search?.trim().toLocaleLowerCase("es") ?? "";
  const logs = MOCK_LOGS.filter((log) => {
    const matchesTerm = !term || [log.user, log.action, log.module, log.entity, log.entityId, log.requestId].some((value) => value?.toLocaleLowerCase("es").includes(term));
    const matchesModule = !filters.module || log.module === filters.module;
    const matchesStatus = !filters.status || log.status === filters.status;
    const timestamp = new Date(log.timestamp).getTime();
    const matchesFrom = !filters.from || timestamp >= new Date(`${filters.from}T00:00:00`).getTime();
    const matchesTo = !filters.to || timestamp <= new Date(`${filters.to}T23:59:59`).getTime();
    return matchesTerm && matchesModule && matchesStatus && matchesFrom && matchesTo;
  });
  return { logs, total: logs.length };
}

export function mockGetLog(id: string) {
  return MOCK_LOGS.find((log) => log.id === id);
}

export function mockAddLog(user: string, action: string, module: string, status: Log["status"] = "success") {
  MOCK_LOGS.unshift({ id: `log-${Date.now()}`, timestamp: new Date().toISOString(), user, action, module, status });
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
