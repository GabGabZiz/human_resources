"use client";

import { useCallback, useEffect, useState } from "react";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import {
  Button,
  Column,
  DataTable,
  EmptyState,
  ErrorState,
  Modal,
  TableSkeleton,
  Toast,
  ToastMessage,
} from "@/components/ui";
import { Log, LogsResponse } from "@/types";

type AuditStatus = "all" | Log["status"];

interface AuditLogRow extends Log {
  occurrenceCount?: number;
  firstOccurrenceAt?: string;
}

interface AuditFilters {
  module: string;
  status: AuditStatus;
  from: string;
  to: string;
}

const EMPTY_FILTERS: AuditFilters = {
  module: "all",
  status: "all",
  from: "",
  to: "",
};

const MODULES = [
  "Autenticacion",
  "Convocatorias",
  "Asignaturas",
  "Candidatos",
  "Hojas de vida",
  "Postulaciones",
  "Evaluaciones",
  "Ternas",
  "Dashboard",
  "Catálogos",
  "Control de acceso",
  "Auditoría",
];

const STATUS_STYLES: Record<Log["status"], { label: string; className: string }> = {
  success: { label: "Exitoso", className: "bg-green-50 text-green-700" },
  warning: { label: "Advertencia", className: "bg-amber-50 text-amber-700" },
  error: { label: "Error", className: "bg-red-50 text-red-700" },
};

export default function AuditPage() {
  return (
    <RequireAuth allowedRoles={["admin"]}>
      <AuditContent />
    </RequireAuth>
  );
}

function AuditContent() {
  const { user } = useAuth();
  const [logs, setLogs] = useState<AuditLogRow[]>([]);
  const [total, setTotal] = useState(0);
  const [filters, setFilters] = useState<AuditFilters>(EMPTY_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState<AuditFilters>(EMPTY_FILTERS);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [exporting, setExporting] = useState(false);
  const [detail, setDetail] = useState<Log | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState("");
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const dateRangeError = filters.from && filters.to && filters.from > filters.to
    ? "La fecha inicial no puede ser posterior a la fecha final."
    : "";
  const activeFilterLabels = describeFilters(appliedFilters);

  const load = useCallback(async (nextFilters: AuditFilters) => {
    setLoading(true);
    setError("");
    try {
      const params = toSearchParams(nextFilters);
      const response = await fetch(`/api/logs?${params.toString()}`, { cache: "no-store" });
      const data = (await response.json()) as LogsResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar los eventos de auditoría.");
      setLogs(compactSessionValidations(data.logs));
      setTotal(data.total);
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar los eventos de auditoría.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load(EMPTY_FILTERS);
  }, [load]);

  function applyFilters() {
    if (dateRangeError) return;
    setAppliedFilters(filters);
    void load(filters);
  }

  function clearFilters() {
    setFilters(EMPTY_FILTERS);
    setAppliedFilters(EMPTY_FILTERS);
    void load(EMPTY_FILTERS);
  }

  async function openDetail(log: AuditLogRow) {
    setDetail(log);
    setDetailLoading(true);
    setDetailError("");
    try {
      const response = await fetch(`/api/logs/${log.id}`, { cache: "no-store" });
      const data = (await response.json()) as { log?: Log; message?: string };
      if (!response.ok || !data.log) throw new Error(data.message ?? "No fue posible cargar el detalle del evento.");
      setDetail({
        ...data.log,
        occurrenceCount: log.occurrenceCount,
        firstOccurrenceAt: log.firstOccurrenceAt,
      } as AuditLogRow);
    } catch (loadError) {
      setDetailError(loadError instanceof Error ? loadError.message : "No fue posible cargar el detalle del evento.");
    } finally {
      setDetailLoading(false);
    }
  }

  async function exportLogs() {
    setExporting(true);
    try {
      const response = await fetch("/api/logs/export", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ ...appliedFilters, actor: user?.fullName }),
      });
      if (!response.ok) {
        const data = (await response.json()) as { message?: string };
        throw new Error(data.message ?? "No fue posible exportar la auditoría.");
      }
      const blob = await response.blob();
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `auditoria-${new Date().toISOString().slice(0, 10)}.csv`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
      setToast({ type: "success", text: `Se exportaron ${total} eventos según los filtros aplicados.` });
      await load(appliedFilters);
    } catch (exportError) {
      setToast({ type: "error", text: exportError instanceof Error ? exportError.message : "No fue posible exportar la auditoría." });
    } finally {
      setExporting(false);
    }
  }

  const validationGroups = logs.filter((log) => (log.occurrenceCount ?? 1) > 1);
  const summarizedValidations = validationGroups.reduce((count, log) => count + (log.occurrenceCount ?? 1), 0);

  const columns: Column<AuditLogRow>[] = [
    {
      key: "timestamp",
      header: "Fecha y hora",
      width: "180px",
      render: (row) => (
        <div>
          <p className="font-medium text-gray-800">{new Date(row.timestamp).toLocaleDateString("es-BO")}</p>
          <p className="mt-1 text-xs text-gray-400">{new Date(row.timestamp).toLocaleTimeString("es-BO", { hour: "2-digit", minute: "2-digit", second: "2-digit" })}</p>
        </div>
      ),
    },
    {
      key: "user",
      header: "Usuario",
      width: "190px",
      render: (row) => <span className="font-semibold text-gray-900">{row.user}</span>,
    },
    {
      key: "action",
      header: "Acción",
      render: (row) => (
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-gray-700">{row.action}</span>
          {(row.occurrenceCount ?? 1) > 1 ? (
            <span className="rounded-full bg-blue-50 px-2.5 py-1 text-[11px] font-semibold text-blue-700">
              {row.occurrenceCount} verificaciones
            </span>
          ) : null}
        </div>
      ),
    },
    {
      key: "module",
      header: "Módulo / recurso",
      width: "200px",
      render: (row) => (
        <div>
          <p className="text-gray-700">{row.module}</p>
          {row.entity ? <p className="mt-1 text-xs text-gray-400">{row.entity}{row.entityId ? ` · ${row.entityId}` : ""}</p> : null}
        </div>
      ),
    },
    {
      key: "status",
      header: "Resultado",
      width: "135px",
      render: (row) => <span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATUS_STYLES[row.status].className}`}>{STATUS_STYLES[row.status].label}</span>,
    },
    {
      key: "__actions__",
      header: "",
      width: "110px",
      render: (row) => <Button size="sm" variant="ghost" onClick={() => void openDetail(row)}>Ver detalle</Button>,
    },
  ];

  if (!user) return null;
  if (user.role !== "admin") {
    return (
      <AppShell user={user} pageTitle="Auditoría">
        <div className="rounded-2xl border border-amber-100 bg-white px-6 py-14 text-center shadow-sm">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-amber-50 text-xl text-amber-600">!</div>
          <h1 className="mt-4 font-bold text-gray-900">Acceso restringido</h1>
          <p className="mx-auto mt-2 max-w-md text-sm text-gray-500">Los registros de auditoría están disponibles únicamente para administradores.</p>
        </div>
      </AppShell>
    );
  }

  return (
    <AppShell user={user} pageTitle="Auditoría">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">Registro de auditoría</h1>
            <p className="mt-1 text-sm text-gray-500">Consulta eventos inmutables del sistema y exporta únicamente los resultados filtrados.</p>
          </div>
          <Button variant="secondary" loading={exporting} disabled={loading || total === 0} onClick={() => void exportLogs()}>
            Exportar CSV
          </Button>
        </div>

        <form
          className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm"
          onSubmit={(event) => {
            event.preventDefault();
            applyFilters();
          }}
        >
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <select value={filters.module} onChange={(event) => setFilters((current) => ({ ...current, module: event.target.value }))} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600">
              <option value="all">Todos los módulos</option>
              {MODULES.map((module) => <option key={module} value={module}>{module}</option>)}
            </select>
            <select value={filters.status} onChange={(event) => setFilters((current) => ({ ...current, status: event.target.value as AuditStatus }))} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600">
              <option value="all">Todos los resultados</option>
              <option value="success">Exitosos</option>
              <option value="warning">Advertencias</option>
              <option value="error">Errores</option>
            </select>
            <DateField label="Desde" value={filters.from} max={filters.to || undefined} onChange={(from) => setFilters((current) => ({ ...current, from }))} />
            <DateField label="Hasta" value={filters.to} min={filters.from || undefined} onChange={(to) => setFilters((current) => ({ ...current, to }))} />
          </div>
          {dateRangeError ? <p className="mt-2 text-sm font-medium text-red-600">{dateRangeError}</p> : null}
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-gray-100 pt-4">
            <div>
              <p className="text-sm text-gray-500"><span className="font-semibold text-gray-800">{total}</span> eventos encontrados{summarizedValidations > 0 ? ` · ${summarizedValidations} validaciones resumidas en ${validationGroups.length} ${validationGroups.length === 1 ? "fila" : "filas"}` : ""}</p>
              {activeFilterLabels.length > 0 ? <p className="mt-1 text-xs text-gray-400">Filtros activos: {activeFilterLabels.join(" · ")}</p> : null}
            </div>
            <div className="flex gap-2">
              <Button type="button" variant="ghost" onClick={clearFilters}>Limpiar</Button>
              <Button type="submit" disabled={Boolean(dateRangeError) || loading}>Aplicar filtros</Button>
            </div>
          </div>
        </form>

        {loading ? <TableSkeleton rows={5} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={() => void load(appliedFilters)} /> : null}
        {!loading && !error && logs.length === 0 ? <EmptyState title="Sin eventos" description="No hay eventos que coincidan con los filtros aplicados." /> : null}
        {!loading && !error && logs.length > 0 ? <DataTable columns={columns} rows={logs} keyField="id" /> : null}
      </div>

      <AuditDetail log={detail} loading={detailLoading} error={detailError} onClose={() => { setDetail(null); setDetailError(""); }} />
    </AppShell>
  );
}

function DateField({ label, value, min, max, onChange }: { label: string; value: string; min?: string; max?: string; onChange: (value: string) => void }) {
  return (
    <label className="relative">
      <span className="absolute left-3 top-1 text-[10px] font-semibold uppercase tracking-wide text-gray-400">{label}</span>
      <input type="date" value={value} min={min} max={max} onChange={(event) => onChange(event.target.value)} className="h-full min-h-[42px] w-full rounded-lg border border-gray-200 bg-white px-3 pb-1 pt-4 text-sm text-gray-600" />
    </label>
  );
}

function AuditDetail({ log, loading, error, onClose }: { log: AuditLogRow | null; loading: boolean; error: string; onClose: () => void }) {
  return (
    <Modal open={log !== null} title="Detalle del evento" description="Registro de solo lectura generado por el sistema." onClose={onClose} size="lg">
      {loading ? <div className="py-12 text-center text-sm text-gray-400">Cargando detalle...</div> : null}
      {!loading && error ? <div className="rounded-xl border border-red-100 bg-red-50 p-4 text-sm text-red-700">{error}</div> : null}
      {!loading && !error && log ? (
        <div className="space-y-5">
          {(log.occurrenceCount ?? 1) > 1 ? (
            <section className="rounded-xl border border-blue-100 bg-blue-50 p-4 text-sm text-blue-800">
              Esta fila resume {log.occurrenceCount} verificaciones consecutivas de la misma sesión
              {log.firstOccurrenceAt ? ` entre ${new Date(log.firstOccurrenceAt).toLocaleTimeString("es-BO")} y ${new Date(log.timestamp).toLocaleTimeString("es-BO")}` : ""}.
              Los eventos individuales permanecen almacenados y se incluyen en la exportación CSV.
            </section>
          ) : null}
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <DetailItem label="Fecha y hora" value={new Date(log.timestamp).toLocaleString("es-BO")} />
            <DetailItem label="Resultado" value={STATUS_STYLES[log.status].label} />
            <DetailItem label="Usuario" value={log.user} />
            <DetailItem label="Acción" value={log.action} />
            <DetailItem label="Módulo" value={log.module} />
            <DetailItem label="Recurso" value={[log.entity, log.entityId].filter(Boolean).join(" · ") || "No informado"} />
            <DetailItem label="IP enmascarada" value={log.ipMasked ?? "No informada"} />
            <DetailItem label="ID de solicitud" value={log.requestId ?? "No informado"} mono />
          </div>
          {log.context ? <section className="rounded-xl border border-gray-100 bg-gray-50 p-4"><h3 className="text-xs font-bold uppercase tracking-wide text-gray-500">Contexto</h3><p className="mt-2 text-sm leading-6 text-gray-700">{log.context}</p></section> : null}
          {log.before || log.after ? (
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <JsonSnapshot title="Valor anterior" value={log.before} empty="No aplica para este evento." />
              <JsonSnapshot title="Valor nuevo" value={log.after} empty="No aplica para este evento." />
            </div>
          ) : null}
          <div className="flex justify-end border-t border-gray-100 pt-5"><Button variant="secondary" onClick={onClose}>Cerrar</Button></div>
        </div>
      ) : null}
    </Modal>
  );
}

function DetailItem({ label, value, mono = false }: { label: string; value: string; mono?: boolean }) {
  return <div className="rounded-xl border border-gray-100 p-3"><p className="text-[10px] font-bold uppercase tracking-wide text-gray-400">{label}</p><p className={`mt-1 break-words text-sm text-gray-800 ${mono ? "font-mono" : "font-medium"}`}>{value}</p></div>;
}

function JsonSnapshot({ title, value, empty }: { title: string; value?: Record<string, unknown>; empty: string }) {
  return <section><h3 className="mb-2 text-xs font-bold uppercase tracking-wide text-gray-500">{title}</h3><pre className="min-h-24 overflow-x-auto rounded-xl bg-gray-950 p-4 text-xs leading-6 text-gray-100">{value ? JSON.stringify(value, null, 2) : empty}</pre></section>;
}

function toSearchParams(filters: AuditFilters) {
  const params = new URLSearchParams();
  if (filters.module !== "all") params.set("module", filters.module);
  if (filters.status !== "all") params.set("status", filters.status);
  if (filters.from) params.set("from", filters.from);
  if (filters.to) params.set("to", filters.to);
  params.set("size", "500");
  return params;
}

function describeFilters(filters: AuditFilters) {
  const labels: string[] = [];
  if (filters.module !== "all") labels.push(`Módulo: ${filters.module}`);
  if (filters.status !== "all") labels.push(`Resultado: ${STATUS_STYLES[filters.status].label}`);
  if (filters.from) labels.push(`Desde: ${filters.from}`);
  if (filters.to) labels.push(`Hasta: ${filters.to}`);
  return labels;
}

function compactSessionValidations(source: Log[]): AuditLogRow[] {
  const rows: AuditLogRow[] = [];
  for (const log of source) {
    const previous = rows.at(-1);
    const isRoutineValidation = log.action === "Validó la sesión activa" && log.status === "success";
    const previousIsSameValidation = previous
      && previous.action === log.action
      && previous.user === log.user
      && previous.status === log.status
      && previous.module === log.module;
    const previousOldest = previous?.firstOccurrenceAt ?? previous?.timestamp;
    const withinOneMinute = previousOldest
      ? Math.abs(new Date(previousOldest).getTime() - new Date(log.timestamp).getTime()) <= 60_000
      : false;

    if (isRoutineValidation && previousIsSameValidation && withinOneMinute) {
      previous.occurrenceCount = (previous.occurrenceCount ?? 1) + 1;
      previous.firstOccurrenceAt = log.timestamp;
      continue;
    }
    rows.push({
      ...log,
      occurrenceCount: 1,
      firstOccurrenceAt: log.timestamp,
    });
  }
  return rows;
}
