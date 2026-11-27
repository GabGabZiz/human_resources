"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import { Button, EmptyState, ErrorState, Modal, SearchBar, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import {
  CandidateEvaluation,
  ConvocatoriesResponse,
  Convocatory,
  EvaluationCriterion,
  EvaluationsResponse,
} from "@/types";

export default function EvaluationsPage() {
  return <RequireAuth><EvaluationsContent /></RequireAuth>;
}

function EvaluationsContent() {
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const router = useRouter();
  const searchParams = useSearchParams();
  const linkedPostulation = searchParams.get("postulation");
  const [criteria, setCriteria] = useState<EvaluationCriterion[]>([]);
  const [evaluations, setEvaluations] = useState<CandidateEvaluation[]>([]);
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [convocatory, setConvocatory] = useState("all");
  const [status, setStatus] = useState<"all" | CandidateEvaluation["status"]>("all");
  const [editing, setEditing] = useState<CandidateEvaluation | null>(null);
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const initializedConvocatory = useRef(false);

  const load = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const [evaluationResponse, convocatoryResponse] = await Promise.all([
        fetch("/api/evaluations", { cache: "no-store" }),
        fetch("/api/convocatories", { cache: "no-store" }),
      ]);
      const data = (await evaluationResponse.json()) as EvaluationsResponse & { message?: string };
      const convocatoryData = (await convocatoryResponse.json()) as ConvocatoriesResponse & { message?: string };
      if (!evaluationResponse.ok) throw new Error(data.message ?? "No fue posible cargar las evaluaciones.");
      if (!convocatoryResponse.ok) throw new Error(convocatoryData.message ?? "No fue posible cargar las convocatorias.");
      setCriteria(data.criteria);
      setEvaluations(data.evaluations);
      setConvocatories(convocatoryData.convocatories);
      setTotal(data.total);
      if (!initializedConvocatory.current) {
        const linkedEvaluation = linkedPostulation
          ? data.evaluations.find((item) => item.postulationId === linkedPostulation)
          : undefined;
        const latestConvocatory = [...convocatoryData.convocatories]
          .sort((left, right) => Number(right.id) - Number(left.id))[0];
        setConvocatory(linkedEvaluation?.callId ?? latestConvocatory?.id ?? "all");
        initializedConvocatory.current = true;
      }
    } catch (loadError) { setError(loadError instanceof Error ? loadError.message : "No fue posible cargar las evaluaciones."); }
    finally { setLoading(false); }
  }, [linkedPostulation]);

  useEffect(() => { void load(); }, [load]);

  const ranked = useMemo(() => {
    const term = search.trim().toLocaleLowerCase("es");
    return evaluations
      .filter((item) => (!linkedPostulation || item.postulationId === linkedPostulation) && (convocatory === "all" || item.callId === convocatory) && (status === "all" || item.status === status) && (!term || item.candidateName.toLocaleLowerCase("es").includes(term) || item.convocatoryTitle.toLocaleLowerCase("es").includes(term)));
  }, [evaluations, search, convocatory, status, linkedPostulation]);

  async function saveEvaluation(evaluation: CandidateEvaluation, statusValue: CandidateEvaluation["status"]) {
    setSaving(true);
    try {
      const response = await fetch(`/api/evaluations/${evaluation.id}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ scores: evaluation.scores, comment: evaluation.comment, evaluator: user?.fullName, status: statusValue }) });
      const data = (await response.json()) as { evaluation?: CandidateEvaluation; message?: string };
      if (!response.ok || !data.evaluation) throw new Error(data.message ?? "No fue posible guardar la evaluación.");
      await load();
      setEditing(null); setToast({ type: "success", text: statusValue === "completed" ? "Calificaciones enviadas correctamente." : "Borrador guardado." });
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible guardar." }); }
    finally { setSaving(false); }
  }

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Evaluación y ranking">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div><h1 className="text-2xl font-bold tracking-tight text-gray-900">Evaluación y ranking</h1><p className="mt-1 text-sm text-gray-500">Registra calificaciones y consulta el ranking entregado por el servicio.</p></div>
        </div>

        {linkedPostulation ? <div className="mb-5 flex items-center justify-between rounded-xl border border-purple-100 bg-purple-50 px-4 py-3 text-sm text-purple-700"><span>Mostrando la evaluación de la postulación seleccionada.</span><button type="button" className="font-semibold hover:underline" onClick={() => router.replace("/home/evaluations")}>Ver todas</button></div> : null}

        <div className="mb-5 rounded-xl border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-700">{total} candidatos en etapa evaluable. El backend calcula el puntaje ponderado y la posición dentro de cada convocatoria.</div>

        <section className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-[1fr_280px_180px_auto]">
            <SearchBar value={search} onChange={setSearch} placeholder="Buscar candidato o convocatoria..." />
            <select aria-label="Filtrar evaluaciones por convocatoria" value={convocatory} onChange={(event) => setConvocatory(event.target.value)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"><option value="all">Todas las convocatorias</option>{[...convocatories].sort((left, right) => Number(right.id) - Number(left.id)).map((item) => <option key={item.id} value={item.id}>{item.title.replace("Convocatoria para ", "")}</option>)}</select>
            <select value={status} onChange={(event) => setStatus(event.target.value as typeof status)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"><option value="all">Todos los estados</option><option value="completed">Completadas</option><option value="draft">Borradores</option></select>
            <Button variant="ghost" onClick={() => { setSearch(""); setConvocatory("all"); setStatus("all"); }}>Limpiar</Button>
          </div>
        </section>

        {loading ? <TableSkeleton rows={6} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={load} /> : null}
        {!loading && !error && ranked.length === 0 ? <EmptyState title="Sin evaluaciones" description="No hay candidatos que coincidan con los filtros seleccionados." /> : null}
        {!loading && !error && ranked.length ? <RankingTable evaluations={ranked} canWrite={canWrite} onEdit={setEditing} /> : null}
      </div>

      {canWrite && editing ? <EvaluationModal key={editing.id} evaluation={editing} criteria={criteria} saving={saving} onClose={() => setEditing(null)} onSave={saveEvaluation} /> : null}
    </AppShell>
  );
}

function RankingTable({ evaluations, canWrite, onEdit }: { evaluations: CandidateEvaluation[]; canWrite: boolean; onEdit: (item: CandidateEvaluation) => void }) {
  const hasDrafts = canWrite && evaluations.some((item) => item.status === "draft");
  return <div className="overflow-hidden rounded-2xl border border-gray-100 bg-white shadow-sm"><div className="overflow-x-auto"><table className="w-full min-w-[900px] text-left text-sm"><thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase tracking-wide text-gray-400"><tr><th className="w-16 px-4 py-3">Puesto</th><th className="px-4 py-3">Candidato</th><th className="px-4 py-3">Convocatoria</th><th className="px-4 py-3">Evaluador</th><th className="px-4 py-3">Completitud</th><th className="px-4 py-3">Evaluación</th><th className="px-4 py-3">Cumplimiento</th>{hasDrafts ? <th className="px-4 py-3 text-right">Acción</th> : null}</tr></thead><tbody className="divide-y divide-gray-100">{evaluations.map((item) => <tr key={item.id} className="hover:bg-gray-50/70"><td className="px-4 py-4"><span className={`inline-flex h-8 w-8 items-center justify-center rounded-full text-xs font-bold ${item.rank && item.rank <= 3 ? "bg-purple-100 text-purple-700" : "bg-gray-100 text-gray-500"}`}>{item.rank ?? "—"}</span></td><td className="px-4 py-4 font-semibold text-gray-900">{item.candidateName}</td><td className="max-w-[230px] px-4 py-4 text-gray-500"><span className="block truncate" title={item.convocatoryTitle}>{item.convocatoryTitle.replace("Convocatoria para ", "")}</span></td><td className="px-4 py-4 text-gray-500">{item.evaluator || "Sin asignar"}</td><td className="px-4 py-4"><Completion value={item.completionPercentage ?? 0} /></td><td className="px-4 py-4"><Score value={item.totalScore} /></td><td className="px-4 py-4"><RequirementCompliance percentage={item.requirementCompliancePercentage} mandatoryMet={item.mandatoryRequirementsMet} /></td>{hasDrafts ? <td className="px-4 py-4 text-right">{item.status === "draft" ? <Button size="sm" variant="secondary" onClick={() => onEdit(item)}>Evaluar</Button> : null}</td> : null}</tr>)}</tbody></table></div></div>;
}

function EvaluationModal({ evaluation, criteria, saving, onClose, onSave }: { evaluation: CandidateEvaluation; criteria: EvaluationCriterion[]; saving: boolean; onClose: () => void; onSave: (evaluation: CandidateEvaluation, status: CandidateEvaluation["status"]) => Promise<void> }) {
  const [form, setForm] = useState(evaluation);
  const calculatedTotal = criteria.reduce(
    (total, criterion) => total + (form.scores[criterion.id] ?? 0) * criterion.weight / 100,
    0,
  );
  return <Modal open title={`Evaluar a ${evaluation.candidateName}`} description={evaluation.convocatoryTitle} onClose={() => !saving && onClose()} size="lg"><div className="space-y-5"><div className="rounded-xl border border-blue-100 bg-blue-50 p-4"><p className="text-xs font-semibold uppercase tracking-wide text-blue-600">Completitud del perfil</p><p className="mt-1 text-2xl font-bold text-blue-800">{(evaluation.completionPercentage ?? 0).toFixed(1)}%</p><p className="mt-1 text-xs text-blue-600">Calculada con la ponderación predeterminada utilizada en ternas.</p></div>{criteria.map((criterion) => <div key={criterion.id} className="rounded-xl border border-gray-100 p-4"><div className="flex items-start justify-between gap-4"><div><label htmlFor={`score-${criterion.id}`} className="text-sm font-bold text-gray-800">{criterion.label}</label><p className="mt-1 text-xs text-gray-400">{criterion.description} · Peso {criterion.weight}%</p></div><span className="text-lg font-bold text-[var(--ucb-purple)]">{form.scores[criterion.id] ?? 0}</span></div><div className="mt-3 flex items-center gap-3"><input id={`score-${criterion.id}`} type="range" min="0" max="100" step="1" value={form.scores[criterion.id] ?? 0} onChange={(event) => setForm((current) => ({ ...current, scores: { ...current.scores, [criterion.id]: Number(event.target.value) } }))} className="w-full accent-[var(--ucb-purple)]" /><input aria-label={`Calificación de ${criterion.label}`} type="number" min="0" max="100" value={form.scores[criterion.id] ?? 0} onChange={(event) => setForm((current) => ({ ...current, scores: { ...current.scores, [criterion.id]: Math.min(100, Math.max(0, Number(event.target.value))) } }))} className="w-20 rounded-lg border border-gray-200 px-2 py-1.5 text-center text-sm" /></div></div>)}<label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Observaciones</span><textarea rows={4} value={form.comment} onChange={(event) => setForm((current) => ({ ...current, comment: event.target.value }))} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm" placeholder="Registra fortalezas, riesgos o aspectos pendientes..." /></label><div className="rounded-xl bg-purple-50 p-4"><p className="text-sm font-semibold text-purple-800">Puntaje ponderado estimado: {calculatedTotal.toFixed(1)} / 100</p><p className="mt-1 text-xs leading-5 text-purple-600">Al guardar, el backend validará las calificaciones, calculará el valor definitivo y actualizará el ranking de la convocatoria.</p></div><div className="flex flex-wrap justify-end gap-3 border-t border-gray-100 pt-5"><Button variant="ghost" onClick={onClose} disabled={saving}>Cancelar</Button><Button variant="secondary" loading={saving} onClick={() => void onSave(form, "draft")}>Guardar borrador</Button><Button loading={saving} onClick={() => void onSave(form, "completed")}>Completar evaluación</Button></div></div></Modal>;
}
function Score({ value }: { value: number }) { const style = value >= 80 ? "bg-green-50 text-green-700" : value >= 65 ? "bg-amber-50 text-amber-700" : "bg-red-50 text-red-700"; return <span className={`inline-flex rounded-lg px-3 py-1.5 text-sm font-bold ${style}`}>{value.toFixed(1)}</span>; }
function Completion({ value }: { value: number }) { const style = value >= 80 ? "bg-blue-100 text-blue-800" : value >= 60 ? "bg-blue-50 text-blue-700" : "bg-gray-100 text-gray-600"; return <span className={`inline-flex min-w-16 justify-center rounded-lg px-3 py-1.5 text-sm font-bold ${style}`}>{value.toFixed(1)}%</span>; }
function RequirementCompliance({ percentage, mandatoryMet }: { percentage: number; mandatoryMet: boolean }) {
  const normalizedPercentage = Number.isFinite(percentage) ? percentage : 0;
  const classification = normalizedPercentage >= 100
    ? { label: "Cumple con todo", style: "bg-green-50 text-green-700" }
    : mandatoryMet
      ? { label: "Cumplimiento satisfactorio", style: "bg-amber-50 text-amber-700" }
      : { label: "No cumple", style: "bg-red-50 text-red-700" };
  return <div className="flex flex-col items-start gap-1"><span className={`rounded-full px-3 py-1 text-xs font-semibold ${classification.style}`}>{classification.label}</span><span className="pl-2 text-xs text-gray-400">{normalizedPercentage.toFixed(1)}% de requisitos</span></div>;
}
