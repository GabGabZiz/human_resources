"use client";

import { useCallback, useEffect, useState } from "react";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import { Button, Column, DataTable, EmptyState, ErrorState, Modal, SearchBar, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import {
  DispositionBatch,
  DispositionCandidate,
  DispositionPreview,
  RetentionAction,
  RetentionPolicy,
  RetentionResponse,
} from "@/types";

type RetentionTab = "disposition" | "policies" | "history";
type CandidateStatusFilter = "all" | DispositionCandidate["status"];

interface RetentionFilters {
  search: string;
  policyId: string;
  status: CandidateStatusFilter;
}

const EMPTY_FILTERS: RetentionFilters = { search: "", policyId: "all", status: "all" };

const ACTION_LABELS: Record<RetentionAction, string> = {
  delete: "Eliminar",
  anonymize: "Anonimizar",
};

const STATUS_LABELS: Record<DispositionCandidate["status"], { label: string; className: string }> = {
  eligible: { label: "Listo", className: "bg-green-50 text-green-700" },
  blocked: { label: "Bloqueado", className: "bg-amber-50 text-amber-700" },
  processed: { label: "Procesado", className: "bg-indigo-50 text-indigo-700" },
  failed: { label: "Fallido", className: "bg-red-50 text-red-700" },
};

export default function RetentionPage() {
  return <RequireAuth><RetentionContent /></RequireAuth>;
}

function RetentionContent() {
  const { user } = useAuth();
  const [data, setData] = useState<RetentionResponse | null>(null);
  const [tab, setTab] = useState<RetentionTab>("disposition");
  const [filters, setFilters] = useState<RetentionFilters>(EMPTY_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState<RetentionFilters>(EMPTY_FILTERS);
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reviewing, setReviewing] = useState(false);
  const [preview, setPreview] = useState<DispositionPreview | null>(null);
  const [mode, setMode] = useState<DispositionBatch["mode"]>("simulation");
  const [confirmation, setConfirmation] = useState("");
  const [running, setRunning] = useState(false);
  const [result, setResult] = useState<DispositionBatch | null>(null);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async (nextFilters: RetentionFilters) => {
    setLoading(true);
    setError("");
    try {
      const params = new URLSearchParams();
      if (nextFilters.search.trim()) params.set("search", nextFilters.search.trim());
      if (nextFilters.policyId !== "all") params.set("policyId", nextFilters.policyId);
      if (nextFilters.status !== "all") params.set("status", nextFilters.status);
      const response = await fetch(`/api/retention?${params.toString()}`, { cache: "no-store" });
      const responseData = (await response.json()) as RetentionResponse & { message?: string };
      if (!response.ok) throw new Error(responseData.message ?? "No fue posible cargar la información de retención.");
      setData(responseData);
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar la información de retención.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(EMPTY_FILTERS); }, [load]);

  function applyFilters() {
    setAppliedFilters(filters);
    setSelectedIds([]);
    void load(filters);
  }

  function clearFilters() {
    setFilters(EMPTY_FILTERS);
    setAppliedFilters(EMPTY_FILTERS);
    setSelectedIds([]);
    void load(EMPTY_FILTERS);
  }

  function toggleCandidate(id: string) {
    setSelectedIds((current) => current.includes(id) ? current.filter((candidateId) => candidateId !== id) : [...current, id]);
  }

  async function reviewDisposition() {
    setReviewing(true);
    try {
      const response = await fetch("/api/retention/disposition/preview", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ candidateIds: selectedIds }),
      });
      const responseData = (await response.json()) as { preview?: DispositionPreview; message?: string };
      if (!response.ok || !responseData.preview) throw new Error(responseData.message ?? "No fue posible preparar el resumen de disposición.");
      setPreview(responseData.preview);
      setMode("simulation");
      setConfirmation("");
    } catch (reviewError) {
      setToast({ type: "error", text: reviewError instanceof Error ? reviewError.message : "No fue posible preparar el resumen de disposición." });
    } finally {
      setReviewing(false);
    }
  }

  async function runDisposition() {
    setRunning(true);
    try {
      const response = await fetch("/api/retention/disposition", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ candidateIds: selectedIds, mode, confirmation, actor: user?.fullName }),
      });
      const responseData = (await response.json()) as { batch?: DispositionBatch; message?: string };
      if (!response.ok || !responseData.batch) throw new Error(responseData.message ?? "No fue posible procesar el lote de disposición.");
      setPreview(null);
      setResult(responseData.batch);
      setSelectedIds([]);
      await load(appliedFilters);
    } catch (runError) {
      setToast({ type: "error", text: runError instanceof Error ? runError.message : "No fue posible procesar el lote de disposición." });
    } finally {
      setRunning(false);
    }
  }

  if (!user) return null;
  if (user.role !== "admin") {
    return <AppShell user={user} pageTitle="Retención"><RestrictedState /></AppShell>;
  }

  const selectableCandidates = data?.candidates.filter((candidate) => candidate.status === "eligible" || candidate.status === "blocked") ?? [];
  const allVisibleSelected = selectableCandidates.length > 0 && selectableCandidates.every((candidate) => selectedIds.includes(candidate.id));

  const candidateColumns: Column<DispositionCandidate>[] = [
    {
      key: "selection",
      header: "",
      width: "45px",
      render: (row) => <input aria-label={`Seleccionar ${row.reference}`} type="checkbox" checked={selectedIds.includes(row.id)} disabled={row.status === "processed" || row.status === "failed"} onChange={() => toggleCandidate(row.id)} className="h-4 w-4 accent-[var(--ucb-purple)]" />,
    },
    { key: "reference", header: "Expediente", width: "155px", render: (row) => <div><p className="font-semibold text-gray-900">{row.reference}</p><p className="mt-1 text-xs text-gray-400">{row.holder}</p></div> },
    { key: "documentType", header: "Tipo documental", render: (row) => <span>{row.documentType}</span> },
    { key: "baseDate", header: "Fecha base", width: "135px", render: (row) => formatDate(row.baseDate) },
    { key: "dueDate", header: "Vencimiento", width: "135px", render: (row) => formatDate(row.dueDate) },
    { key: "action", header: "Acción", width: "120px", render: (row) => <span className="font-medium text-gray-700">{ACTION_LABELS[row.action]}</span> },
    { key: "status", header: "Estado", width: "165px", render: (row) => <div><span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATUS_LABELS[row.status].className}`}>{STATUS_LABELS[row.status].label}</span>{row.blockReason ? <p className="mt-2 text-xs leading-5 text-amber-700">{row.blockReason}</p> : null}</div> },
  ];

  const batchColumns: Column<DispositionBatch>[] = [
    { key: "certificateId", header: "Acta / reporte", width: "160px", render: (row) => <div><p className="font-semibold text-gray-900">{row.certificateId}</p><p className="mt-1 text-xs text-gray-400">{row.mode === "simulation" ? "Simulación" : "Ejecución"}</p></div> },
    { key: "createdAt", header: "Fecha de corte", width: "180px", render: (row) => new Date(row.createdAt).toLocaleString("es-BO") },
    { key: "requestedBy", header: "Responsable", render: (row) => row.requestedBy },
    { key: "total", header: "Resultado", width: "230px", render: (row) => <p className="text-xs leading-5 text-gray-600"><span className="font-semibold text-green-700">{row.succeeded} procesados</span> · <span className="text-amber-700">{row.excluded} excluidos</span> · <span className="text-red-700">{row.failed} fallidos</span></p> },
    { key: "__actions__", header: "", width: "130px", render: (row) => <a href={`/api/retention/batches/${row.id}/certificate`} download><Button size="sm" variant="ghost">Descargar</Button></a> },
  ];

  return (
    <AppShell user={user} pageTitle="Retención">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <div className="mb-6">
          <h1 className="text-2xl font-bold text-gray-900">Retención y disposición</h1>
          <p className="mt-1 text-sm text-gray-500">Revisa vencimientos, bloqueos y resultados antes de eliminar o anonimizar información.</p>
        </div>

        {data ? <SummaryCards data={data} /> : null}

        <div className="mb-5 flex gap-1 overflow-x-auto rounded-xl border border-gray-100 bg-white p-1 shadow-sm">
          <TabButton active={tab === "disposition"} onClick={() => setTab("disposition")}>Expedientes para disposición</TabButton>
          <TabButton active={tab === "policies"} onClick={() => setTab("policies")}>Políticas vigentes</TabButton>
          <TabButton active={tab === "history"} onClick={() => setTab("history")}>Lotes y actas</TabButton>
        </div>

        {loading ? <TableSkeleton rows={5} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={() => void load(appliedFilters)} /> : null}
        {!loading && !error && data && tab === "disposition" ? (
          <>
            <section className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
              <div className="grid grid-cols-1 gap-3 lg:grid-cols-[1fr_250px_190px_auto]">
                <SearchBar value={filters.search} onChange={(search) => setFilters((current) => ({ ...current, search }))} placeholder="Expediente, titular o tipo documental..." />
                <select value={filters.policyId} onChange={(event) => setFilters((current) => ({ ...current, policyId: event.target.value }))} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600">
                  <option value="all">Todas las políticas</option>
                  {data.policies.map((policy) => <option key={policy.id} value={policy.id}>{policy.name}</option>)}
                </select>
                <select value={filters.status} onChange={(event) => setFilters((current) => ({ ...current, status: event.target.value as CandidateStatusFilter }))} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600">
                  <option value="all">Todos los estados</option><option value="eligible">Listos</option><option value="blocked">Bloqueados</option><option value="processed">Procesados</option><option value="failed">Fallidos</option>
                </select>
                <div className="flex gap-2"><Button variant="ghost" onClick={clearFilters}>Limpiar</Button><Button onClick={applyFilters}>Aplicar</Button></div>
              </div>
            </section>
            {data.candidates.length === 0 ? <EmptyState title="Sin expedientes" description="No hay expedientes que coincidan con los filtros aplicados." /> : (
              <>
                <div className="mb-3 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-purple-100 bg-purple-50 px-4 py-3">
                  <label className="flex items-center gap-2 text-sm font-medium text-purple-900"><input type="checkbox" checked={allVisibleSelected} onChange={() => setSelectedIds(allVisibleSelected ? [] : selectableCandidates.map((candidate) => candidate.id))} className="h-4 w-4 accent-[var(--ucb-purple)]" />Seleccionar expedientes visibles disponibles</label>
                  <div className="flex items-center gap-3"><span className="text-sm font-semibold text-purple-800">{selectedIds.length} seleccionados</span><Button size="sm" disabled={selectedIds.length === 0} loading={reviewing} onClick={() => void reviewDisposition()}>Revisar disposición</Button></div>
                </div>
                <DataTable columns={candidateColumns} rows={data.candidates} keyField="id" />
              </>
            )}
          </>
        ) : null}
        {!loading && !error && data && tab === "policies" ? <PoliciesPanel policies={data.policies} /> : null}
        {!loading && !error && data && tab === "history" ? <DataTable columns={batchColumns} rows={data.batches} keyField="id" emptyMessage="Todavía no se generaron lotes de disposición." /> : null}
      </div>

      <ReviewModal preview={preview} mode={mode} confirmation={confirmation} running={running} onModeChange={(nextMode) => { setMode(nextMode); setConfirmation(""); }} onConfirmationChange={setConfirmation} onClose={() => !running && setPreview(null)} onRun={() => void runDisposition()} />
      <ResultModal batch={result} onClose={() => setResult(null)} />
    </AppShell>
  );
}

function SummaryCards({ data }: { data: RetentionResponse }) {
  const cards = [
    { label: "Políticas activas", value: data.summary.activePolicies, note: "Configuraciones vigentes", tone: "text-indigo-700 bg-indigo-50" },
    { label: "Listos para disposición", value: data.summary.readyForDisposition, note: "Validado por el servicio", tone: "text-green-700 bg-green-50" },
    { label: "Bloqueos legales", value: data.summary.legallyBlocked, note: "Excluidos automáticamente", tone: "text-amber-700 bg-amber-50" },
    { label: "Lotes ejecutados", value: data.summary.completedBatches, note: "Con acta disponible", tone: "text-purple-700 bg-purple-50" },
  ];
  return <div className="mb-5 grid gap-4" style={{ gridTemplateColumns: "repeat(auto-fit, minmax(210px, 1fr))" }}>{cards.map((card) => <section key={card.label} className="min-h-32 rounded-2xl border border-gray-100 bg-white px-5 py-4 shadow-sm"><div className={`inline-flex rounded-lg px-2.5 py-1 text-xs font-semibold ${card.tone}`}>{card.label}</div><p className="mt-3 text-3xl font-bold text-gray-900">{card.value}</p><p className="mt-1 text-xs text-gray-400">{card.note}</p></section>)}</div>;
}

function PoliciesPanel({ policies }: { policies: RetentionPolicy[] }) {
  return <div className="grid gap-4" style={{ gridTemplateColumns: "repeat(auto-fit, minmax(360px, 1fr))" }}>{policies.map((policy) => <section key={policy.id} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><div className="flex items-start justify-between gap-4"><div><p className="text-xs font-semibold uppercase tracking-wide text-[var(--ucb-purple)]">{policy.documentType}</p><h2 className="mt-1 font-bold text-gray-900">{policy.name}</h2></div><span className={`rounded-full px-3 py-1 text-xs font-semibold ${policy.status === "active" ? "bg-green-50 text-green-700" : "bg-gray-100 text-gray-600"}`}>{policy.status === "active" ? "Activa" : "Inactiva"}</span></div><dl className="mt-5 grid grid-cols-1 gap-4 border-t border-gray-100 pt-4 sm:grid-cols-2"><PolicyValue label="Fecha base" value={policy.baseDateField} /><PolicyValue label="Plazo" value={policy.retentionPeriodLabel} /><PolicyValue label="Acción final" value={ACTION_LABELS[policy.action]} /><PolicyValue label="Última revisión" value={new Date(policy.reviewedAt).toLocaleDateString("es-BO")} /></dl><p className="mt-4 rounded-xl bg-gray-50 p-3 text-xs leading-5 text-gray-600"><span className="font-semibold">Fundamento:</span> {policy.legalBasis}</p></section>)}</div>;
}

function PolicyValue({ label, value }: { label: string; value: string }) {
  return <div><dt className="text-[10px] font-bold uppercase tracking-wide text-gray-400">{label}</dt><dd className="mt-1 text-sm font-medium text-gray-700">{value}</dd></div>;
}

function TabButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: React.ReactNode }) {
  return <button type="button" onClick={onClick} className={`whitespace-nowrap rounded-lg px-4 py-2.5 text-sm font-semibold transition ${active ? "bg-[var(--ucb-purple)] text-white shadow-sm" : "text-gray-500 hover:bg-gray-50 hover:text-gray-800"}`}>{children}</button>;
}

function RestrictedState() {
  return <div className="rounded-2xl border border-amber-100 bg-white px-6 py-14 text-center shadow-sm"><div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-amber-50 text-xl text-amber-600">!</div><h1 className="mt-4 font-bold text-gray-900">Permiso especial requerido</h1><p className="mx-auto mt-2 max-w-md text-sm text-gray-500">Sólo responsables con rol administrador pueden ejecutar políticas de retención y disposición.</p></div>;
}

function ReviewModal({ preview, mode, confirmation, running, onModeChange, onConfirmationChange, onClose, onRun }: { preview: DispositionPreview | null; mode: DispositionBatch["mode"]; confirmation: string; running: boolean; onModeChange: (mode: DispositionBatch["mode"]) => void; onConfirmationChange: (value: string) => void; onClose: () => void; onRun: () => void }) {
  return <Modal open={preview !== null} title="Revisar disposición" description="El resumen fue validado por el servicio según las políticas vigentes." onClose={onClose} size="lg">{preview ? <div className="space-y-5"><div className="grid grid-cols-2 gap-3 sm:grid-cols-5"><ReviewMetric label="Seleccionados" value={preview.total} /><ReviewMetric label="Procesables" value={preview.eligible} /><ReviewMetric label="Bloqueados" value={preview.blocked} /><ReviewMetric label="Eliminar" value={preview.deleteCount} /><ReviewMetric label="Anonimizar" value={preview.anonymizeCount} /></div>{preview.warnings.length ? <section className="rounded-xl border border-amber-100 bg-amber-50 p-4"><h3 className="text-sm font-bold text-amber-800">Expedientes que serán excluidos</h3><ul className="mt-2 space-y-1 text-xs leading-5 text-amber-700">{preview.warnings.map((warning) => <li key={warning}>• {warning}</li>)}</ul></section> : null}<fieldset><legend className="text-sm font-bold text-gray-800">Modo de procesamiento</legend><div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2"><ModeOption checked={mode === "simulation"} title="Simulación" description="Genera el reporte sin modificar datos." onClick={() => onModeChange("simulation")} /><ModeOption checked={mode === "execution"} title="Ejecución" description="Aplica eliminación o anonimización. Es irreversible." onClick={() => onModeChange("execution")} danger /></div></fieldset>{mode === "execution" ? <label className="block rounded-xl border border-red-100 bg-red-50 p-4"><span className="text-sm font-bold text-red-800">Confirmación reforzada</span><span className="mt-1 block text-xs text-red-700">Escribe EJECUTAR para confirmar la operación irreversible.</span><input value={confirmation} onChange={(event) => onConfirmationChange(event.target.value)} className="mt-3 w-full rounded-lg border border-red-200 bg-white px-3 py-2 text-sm font-semibold text-gray-800 outline-none focus:ring-2 focus:ring-red-200" placeholder="EJECUTAR" /></label> : null}<div className="flex justify-end gap-3 border-t border-gray-100 pt-5"><Button variant="ghost" disabled={running} onClick={onClose}>Cancelar</Button><Button variant={mode === "execution" ? "danger" : "primary"} loading={running} disabled={mode === "execution" && confirmation !== "EJECUTAR"} onClick={onRun}>{mode === "simulation" ? "Ejecutar simulación" : "Ejecutar disposición"}</Button></div></div> : null}</Modal>;
}

function ReviewMetric({ label, value }: { label: string; value: number }) {
  return <div className="rounded-xl border border-gray-100 bg-gray-50 p-3 text-center"><p className="text-xl font-bold text-gray-900">{value}</p><p className="mt-1 text-[10px] font-semibold uppercase tracking-wide text-gray-400">{label}</p></div>;
}

function ModeOption({ checked, title, description, onClick, danger = false }: { checked: boolean; title: string; description: string; onClick: () => void; danger?: boolean }) {
  return <button type="button" onClick={onClick} className={`rounded-xl border p-4 text-left transition ${checked ? danger ? "border-red-300 bg-red-50 ring-2 ring-red-100" : "border-purple-300 bg-purple-50 ring-2 ring-purple-100" : "border-gray-200 bg-white hover:bg-gray-50"}`}><span className={`text-sm font-bold ${danger ? "text-red-800" : "text-gray-900"}`}>{title}</span><span className="mt-1 block text-xs leading-5 text-gray-500">{description}</span></button>;
}

function ResultModal({ batch, onClose }: { batch: DispositionBatch | null; onClose: () => void }) {
  const outcomeStyles = { ready: "bg-indigo-50 text-indigo-700", processed: "bg-green-50 text-green-700", excluded: "bg-amber-50 text-amber-700", failed: "bg-red-50 text-red-700" };
  const outcomeLabels = { ready: "Preparado", processed: "Procesado", excluded: "Excluido", failed: "Fallido" };
  return <Modal open={batch !== null} title={batch?.mode === "simulation" ? "Simulación completada" : "Resultado de disposición"} description={batch ? `Reporte ${batch.certificateId}` : undefined} onClose={onClose} size="lg">{batch ? <div className="space-y-5"><div className={`rounded-xl border p-4 ${batch.failed > 0 ? "border-amber-100 bg-amber-50" : "border-green-100 bg-green-50"}`}><h3 className={`font-bold ${batch.failed > 0 ? "text-amber-800" : "text-green-800"}`}>{batch.failed > 0 ? "El lote terminó con resultados parciales" : "El lote terminó correctamente"}</h3><p className="mt-1 text-sm text-gray-600">{batch.succeeded} procesados o preparados, {batch.excluded} excluidos y {batch.failed} fallidos.</p></div><div className="max-h-72 space-y-2 overflow-y-auto">{batch.results.map((item) => <div key={item.candidateId} className="flex items-start justify-between gap-4 rounded-xl border border-gray-100 p-3"><div><p className="text-sm font-semibold text-gray-900">{item.reference}</p><p className="mt-1 text-xs leading-5 text-gray-500">{item.message}</p></div><span className={`shrink-0 rounded-full px-3 py-1 text-xs font-semibold ${outcomeStyles[item.outcome]}`}>{outcomeLabels[item.outcome]}</span></div>)}</div><div className="flex flex-wrap justify-end gap-3 border-t border-gray-100 pt-5"><a href={`/api/retention/batches/${batch.id}/certificate`} download><Button variant="secondary">Descargar acta</Button></a><Button onClick={onClose}>Cerrar</Button></div></div> : null}</Modal>;
}

function formatDate(value: string) {
  return new Date(`${value}T12:00:00`).toLocaleDateString("es-BO");
}
