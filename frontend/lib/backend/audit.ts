import { Log, LogsResponse } from "@/types";

export interface BackendAuditEvent {
  id: number | string;
  timestamp: string;
  user: string;
  action: string;
  module: string;
  status: Log["status"];
  entity?: string | null;
  entityId?: string | null;
  requestId?: string | null;
  ipMasked?: string | null;
  context?: string | null;
  before?: Record<string, unknown> | null;
  after?: Record<string, unknown> | null;
}

export interface BackendAuditEventsResponse {
  logs: BackendAuditEvent[];
  total: number;
}

export function toAuditLog(value: BackendAuditEvent): Log {
  return {
    id: String(value.id),
    timestamp: value.timestamp,
    user: value.user,
    action: value.action,
    module: value.module,
    status: value.status,
    entity: value.entity ?? undefined,
    entityId: value.entityId ?? undefined,
    requestId: value.requestId ?? undefined,
    ipMasked: value.ipMasked ?? undefined,
    context: value.context ?? undefined,
    before: value.before ?? undefined,
    after: value.after ?? undefined,
  };
}

export function toAuditLogsResponse(value: BackendAuditEventsResponse): LogsResponse {
  return {
    logs: value.logs.map(toAuditLog),
    total: value.total,
  };
}
