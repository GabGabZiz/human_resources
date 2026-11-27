"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import {
  Button,
  EmptyState,
  ErrorState,
  Modal,
  TableSkeleton,
  Toast,
  ToastMessage,
} from "@/components/ui";
import { Candidate, CandidateDuplicateCase } from "@/types";

type Resolution = "merged" | "linked" | "separate";

export default function DuplicateReviewPage() {
  return (
    <RequireAuth>
      <DuplicateReviewContent />
    </RequireAuth>
  );
}

function DuplicateReviewContent() {
  const router = useRouter();
  const { user } = useAuth();
  const [cases, setCases] = useState<CandidateDuplicateCase[]>([]);
  const [selectedId, setSelectedId] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [resolution, setResolution] = useState<Resolution | null>(null);
  const [primaryId, setPrimaryId] = useState("");
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const response = await fetch("/api/candidates/duplicates", { cache: "no-store" });
      const data = (await response.json()) as { duplicates?: CandidateDuplicateCase[]; message?: string };
      if (!response.ok || !data.duplicates) throw new Error(data.message ?? "No fue posible cargar los casos.");
      setCases(data.duplicates);
      setSelectedId((current) => current || data.duplicates?.find((item) => item.status === "pending")?.id || data.duplicates?.[0]?.id || "");
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar los duplicados.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  const selected = useMemo(() => cases.find((item) => item.id === selectedId) ?? null, [cases, selectedId]);
  const pendingCount = cases.filter((item) => item.status === "pending").length;

  function openResolution(next: Resolution) {
    if (!selected) return;
    setResolution(next);
    setPrimaryId(selected.candidateA.id);
  }

  async function confirmResolution() {
    if (!selected || !resolution) return;
    setSaving(true);
    try {
      const response = await fetch(`/api/candidates/duplicates/${selected.id}/resolve`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          resolution,
          primaryCandidateId: resolution === "merged" ? primaryId : undefined,
          resolvedBy: user?.fullName ?? "Analista",
        }),
      });
      const data = (await response.json()) as { duplicate?: CandidateDuplicateCase; message?: string };
      if (!response.ok || !data.duplicate) throw new Error(data.message ?? "No fue posible resolver el caso.");
      setCases((current) => current.map((item) => item.id === selected.id ? data.duplicate! : item));
      setResolution(null);
      setToast({ type: "success", text: resolutionMessage(resolution) });
      await load();
    } catch (resolveError) {
      setToast({ type: "error", text: resolveError instanceof Error ? resolveError.message : "No fue posible resolver el caso." });
    } finally {
      setSaving(false);
    }
  }

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Revisión de duplicados">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <button type="button" onClick={() => router.push("/home/candidates")} className="mb-3 inline-flex items-center gap-2 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a candidatos</button>
        <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end"><div><h1 className="text-2xl font-bold text-gray-900">Posibles candidatos duplicados</h1><p className="mt-1 text-sm text-gray-500">Compara datos de identidad y contacto antes de decidir.</p></div><span className="rounded-full bg-amber-50 px-4 py-2 text-sm font-semibold text-amber-700">{pendingCount} pendiente{pendingCount === 1 ? "" : "s"}</span></div>
        {loading ? <TableSkeleton rows={5} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={load} /> : null}
        {!loading && !error && cases.length === 0 ? <EmptyState title="No se detectaron duplicados" description="Los candidatos nuevos se compararán automáticamente por documento, correo y nombre." /> : null}
        {!loading && !error && cases.length > 0 ? (
          <div className="grid grid-cols-1 gap-5 xl:grid-cols-[300px_1fr]">
            <aside className="rounded-2xl border border-gray-100 bg-white p-3 shadow-sm"><p className="px-3 pb-2 pt-1 text-xs font-bold uppercase tracking-wide text-gray-400">Casos detectados</p><div className="space-y-2">{cases.map((item) => <button key={item.id} type="button" onClick={() => setSelectedId(item.id)} className={`w-full rounded-xl border p-3 text-left transition ${selectedId === item.id ? "border-[var(--ucb-purple)] bg-purple-50" : "border-transparent hover:bg-gray-50"}`}><div className="flex items-center justify-between gap-2"><span className="truncate text-sm font-semibold text-gray-800">{item.candidateA.name}</span><span className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${item.status === "pending" ? "bg-amber-100 text-amber-700" : "bg-green-100 text-green-700"}`}>{item.status === "pending" ? `${item.score}%` : "Resuelto"}</span></div><p className="mt-1 truncate text-xs text-gray-400">vs. {item.candidateB.name}</p></button>)}</div></aside>
            {selected ? <DuplicateComparison duplicate={selected} onResolve={openResolution} /> : null}
          </div>
        ) : null}
      </div>

      <Modal open={resolution !== null && selected !== null} title={resolutionTitle(resolution)} description="Revisa el efecto de esta acción antes de confirmar." onClose={() => !saving && setResolution(null)} size="md">
        {selected && resolution ? <div><p className="text-sm leading-6 text-gray-600">{resolutionDescription(resolution)}</p>{resolution === "merged" ? <div className="mt-5"><p className="text-sm font-semibold text-gray-800">Perfil que se conservará</p><label className="mt-3 flex cursor-pointer gap-3 rounded-xl border border-gray-200 p-3"><input type="radio" name="primary" checked={primaryId === selected.candidateA.id} onChange={() => setPrimaryId(selected.candidateA.id)} /><span className="text-sm"><strong>{selected.candidateA.name}</strong><br /><span className="text-gray-400">{selected.candidateA.email}</span></span></label><label className="mt-2 flex cursor-pointer gap-3 rounded-xl border border-gray-200 p-3"><input type="radio" name="primary" checked={primaryId === selected.candidateB.id} onChange={() => setPrimaryId(selected.candidateB.id)} /><span className="text-sm"><strong>{selected.candidateB.name}</strong><br /><span className="text-gray-400">{selected.candidateB.email}</span></span></label></div> : null}<div className="mt-6 flex justify-end gap-3"><Button variant="ghost" onClick={() => setResolution(null)} disabled={saving}>Cancelar</Button><Button variant={resolution === "merged" ? "danger" : "primary"} loading={saving} onClick={confirmResolution}>Confirmar decisión</Button></div></div> : null}
      </Modal>
    </AppShell>
  );
}

function DuplicateComparison({ duplicate, onResolve }: { duplicate: CandidateDuplicateCase; onResolve: (resolution: Resolution) => void }) {
  const resolved = duplicate.status === "resolved";
  return <main className="space-y-5"><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start"><div><div className="flex items-center gap-3"><span className="text-3xl font-bold text-[var(--ucb-purple)]">{duplicate.score}%</span><span className="rounded-full bg-purple-50 px-3 py-1 text-xs font-semibold text-purple-700">Coincidencia estimada</span></div><ul className="mt-4 flex flex-wrap gap-2">{duplicate.reasons.map((reason) => <li key={reason} className="rounded-full bg-gray-100 px-3 py-1 text-xs text-gray-600">{reason}</li>)}</ul><p className="mt-3 text-xs text-gray-400">Detectado: {formatAuditDate(duplicate.detectedAt)}</p></div>{resolved ? <div className="text-right"><span className="rounded-full bg-green-100 px-3 py-1 text-xs font-semibold text-green-700">Caso resuelto: {resolutionLabel(duplicate.resolution)}</span><p className="mt-3 text-xs text-gray-400">{duplicate.resolvedBy ? `Por ${duplicate.resolvedBy}` : "Resolución registrada"}{duplicate.resolvedAt ? ` · ${formatAuditDate(duplicate.resolvedAt)}` : ""}</p></div> : null}</div></section><section className="overflow-x-auto rounded-2xl border border-gray-100 bg-white shadow-sm"><div className="min-w-[680px]"><div className="grid grid-cols-[160px_1fr_1fr] border-b border-gray-100 bg-gray-50 text-sm"><div className="p-4 font-semibold text-gray-500">Campo</div><CandidateColumnHeader candidate={duplicate.candidateA} /><CandidateColumnHeader candidate={duplicate.candidateB} /></div>{comparisonRows(duplicate.candidateA, duplicate.candidateB).map((row) => <div key={row.label} className="grid grid-cols-[160px_1fr_1fr] border-b border-gray-50 text-sm"><div className="p-4 font-semibold text-gray-500">{row.label}</div><div className={`p-4 text-gray-800 ${row.same ? "bg-green-50/50" : ""}`}>{row.a || "—"}</div><div className={`border-l border-gray-50 p-4 text-gray-800 ${row.same ? "bg-green-50/50" : ""}`}>{row.b || "—"}</div></div>)}</div></section>{!resolved ? <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Resolver caso</h2><p className="mt-1 text-sm text-gray-500">La decisión quedará registrada en el historial de auditoría.</p><div className="mt-5 grid grid-cols-1 gap-3 sm:grid-cols-3"><DecisionButton title="Fusionar" description="Conservar un perfil y combinar sus hojas de vida e historial." onClick={() => onResolve("merged")} danger /><DecisionButton title="Vincular" description="Mantener ambos perfiles relacionados para revisión." onClick={() => onResolve("linked")} /><DecisionButton title="Son personas distintas" description="Cerrar la coincidencia sin modificar los perfiles." onClick={() => onResolve("separate")} /></div></section> : null}</main>;
}

function CandidateColumnHeader({ candidate }: { candidate: Candidate }) { return <div className="border-l border-gray-100 p-4"><button type="button" onClick={() => window.location.assign(`/home/candidates/${candidate.id}`)} className="font-semibold text-gray-900 hover:text-[var(--ucb-purple)]">{candidate.name}</button><p className="mt-1 text-xs text-gray-400">{candidate.id}</p></div>; }
function DecisionButton({ title, description, onClick, danger = false }: { title: string; description: string; onClick: () => void; danger?: boolean }) { return <button type="button" onClick={onClick} className={`rounded-xl border p-4 text-left transition ${danger ? "border-red-200 hover:bg-red-50" : "border-gray-200 hover:border-[var(--ucb-purple)] hover:bg-purple-50/30"}`}><span className={`text-sm font-bold ${danger ? "text-red-700" : "text-gray-900"}`}>{title}</span><span className="mt-2 block text-xs leading-5 text-gray-500">{description}</span></button>; }
function comparisonRows(a: Candidate, b: Candidate) { const rows = [{ label: "Tipo de documento", a: a.personalData?.documentType ?? "", b: b.personalData?.documentType ?? "" }, { label: "Documento", a: a.documentNumber, b: b.documentNumber }, { label: "Fecha de nacimiento", a: a.personalData?.birthdate ?? "", b: b.personalData?.birthdate ?? "" }, { label: "Correo", a: a.email, b: b.email }, { label: "Teléfono", a: a.phone, b: b.phone }, { label: "Nacionalidad", a: a.personalData?.nationality ?? "", b: b.personalData?.nationality ?? "" }, { label: "Dirección", a: a.address, b: b.address }]; return rows.map((row) => ({ ...row, same: Boolean(row.a) && normalize(row.a) === normalize(row.b) })); }
function normalize(value: string) { return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^a-zA-Z0-9]/g, "").toLowerCase(); }
function formatAuditDate(value: string) { const date = new Date(value); return Number.isNaN(date.getTime()) ? value : new Intl.DateTimeFormat("es-BO", { dateStyle: "medium", timeStyle: "short" }).format(date); }
function resolutionTitle(resolution: Resolution | null) { return resolution === "merged" ? "Fusionar candidatos" : resolution === "linked" ? "Vincular candidatos" : "Marcar como personas distintas"; }
function resolutionDescription(resolution: Resolution) { return resolution === "merged" ? "Los documentos, habilidades y antecedentes se combinarán en el perfil seleccionado. El perfil secundario dejará de aparecer en el listado." : resolution === "linked" ? "Ambos perfiles se conservarán y quedarán relacionados para futuras revisiones." : "Ambos perfiles se conservarán como personas independientes y esta coincidencia no volverá a mostrarse como pendiente."; }
function resolutionLabel(resolution?: CandidateDuplicateCase["resolution"]) { return resolution === "merged" ? "Fusionado" : resolution === "linked" ? "Vinculado" : resolution === "separate" ? "Personas distintas" : "Sin detalle"; }
function resolutionMessage(resolution: Resolution) { return resolution === "merged" ? "Los candidatos fueron fusionados." : resolution === "linked" ? "Los candidatos quedaron vinculados." : "El caso se marcó como personas distintas."; }
