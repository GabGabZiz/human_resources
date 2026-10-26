"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import { Button, ErrorState, InputField, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { CandidateEvaluation, EvaluationsResponse, Trio, TrioPayload } from "@/types";

export default function CreateTrioPage() { return <RequireAuth><CreateTrioContent /></RequireAuth>; }

function CreateTrioContent() {
  const router = useRouter();
  const { user } = useAuth();
  const [convocatories, setConvocatories] = useState<string[]>([]);
  const [convocatory, setConvocatory] = useState("");
  const [candidates, setCandidates] = useState<CandidateEvaluation[]>([]);
  const [selected, setSelected] = useState<string[]>([]);
  const [name, setName] = useState("");
  const [justification, setJustification] = useState("");
  const [loading, setLoading] = useState(true);
  const [loadingCandidates, setLoadingCandidates] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const loadConvocatories = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const response = await fetch("/api/evaluations", { cache: "no-store" });
      const data = (await response.json()) as EvaluationsResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las convocatorias.");
      setConvocatories(Array.from(new Set(data.evaluations.map((item) => item.convocatoryTitle))));
    } catch (loadError) { setError(loadError instanceof Error ? loadError.message : "No fue posible cargar las convocatorias."); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { void loadConvocatories(); }, [loadConvocatories]);

  async function selectConvocatory(value: string) {
    setConvocatory(value); setSelected([]); setCandidates([]);
    if (!value) return;
    setLoadingCandidates(true);
    try {
      const response = await fetch(`/api/trios/eligible?convocatory=${encodeURIComponent(value)}`, { cache: "no-store" });
      const data = (await response.json()) as { candidates?: CandidateEvaluation[]; message?: string };
      if (!response.ok || !data.candidates) throw new Error(data.message ?? "No fue posible cargar candidatos elegibles.");
      setCandidates(data.candidates);
    } catch (loadError) { setToast({ type: "error", text: loadError instanceof Error ? loadError.message : "No fue posible cargar candidatos." }); }
    finally { setLoadingCandidates(false); }
  }

  function toggleCandidate(id: string) {
    setSelected((current) => {
      if (current.includes(id)) return current.filter((item) => item !== id);
      if (current.length === 3) { setToast({ type: "error", text: "Una terna sólo puede tener tres integrantes." }); return current; }
      return [...current, id];
    });
  }

  const selectedCandidates = useMemo(() => selected.flatMap((id) => { const candidate = candidates.find((item) => item.id === id); return candidate ? [candidate] : []; }), [selected, candidates]);

  async function create(status: TrioPayload["status"]) {
    if (!name.trim() || !convocatory || selected.length !== 3 || !justification.trim()) {
      setToast({ type: "error", text: "Completa los datos y selecciona exactamente tres candidatos." }); return;
    }
    setSaving(true);
    try {
      const response = await fetch("/api/trios", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ name, convocatoryTitle: convocatory, justification, evaluationIds: selected, status, createdBy: user?.fullName ?? "Usuario" } satisfies TrioPayload) });
      const data = (await response.json()) as { trio?: Trio; message?: string };
      if (!response.ok || !data.trio) throw new Error(data.message ?? "No fue posible crear la terna.");
      router.push("/home/trios");
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible crear la terna." }); }
    finally { setSaving(false); }
  }

  if (!user) return null;
  return <AppShell user={user} pageTitle="Crear terna"><Toast message={toast} onClose={() => setToast(null)} /><div className="mx-auto max-w-6xl"><button type="button" onClick={() => router.push("/home/trios")} className="mb-4 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a ternas</button><div className="mb-6"><h1 className="text-2xl font-bold text-gray-900">Nueva terna</h1><p className="mt-1 text-sm text-gray-500">Selecciona manualmente tres candidatos elegibles y documenta el motivo de la conformación.</p></div>{loading ? <TableSkeleton rows={4} /> : null}{!loading && error ? <ErrorState message={error} onRetry={loadConvocatories} /> : null}{!loading && !error ? <div className="grid grid-cols-1 gap-5 xl:grid-cols-3"><div className="space-y-5 xl:col-span-2"><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">1. Datos generales</h2><div className="mt-5 grid grid-cols-1 gap-5 md:grid-cols-2"><InputField label="Nombre de la terna" required value={name} onChange={(event) => setName(event.target.value)} placeholder="Ej. Terna Frontend 2026" /><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Convocatoria *</span><select value={convocatory} onChange={(event) => void selectConvocatory(event.target.value)} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm"><option value="">Selecciona una convocatoria</option>{convocatories.map((item) => <option key={item} value={item}>{item.replace("Convocatoria para ", "")}</option>)}</select></label></div></section><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div className="flex items-center justify-between"><div><h2 className="font-bold text-gray-900">2. Integrantes</h2><p className="mt-1 text-sm text-gray-500">La API entrega los candidatos elegibles; tú decides cuáles integrar.</p></div><span className="rounded-full bg-purple-50 px-3 py-1 text-xs font-bold text-purple-700">{selected.length}/3</span></div>{loadingCandidates ? <div className="mt-5"><TableSkeleton rows={3} /></div> : null}{!loadingCandidates && !convocatory ? <p className="mt-6 rounded-xl bg-gray-50 p-5 text-center text-sm text-gray-500">Selecciona una convocatoria para cargar sus candidatos.</p> : null}{!loadingCandidates && convocatory && candidates.length < 3 ? <p className="mt-6 rounded-xl border border-amber-100 bg-amber-50 p-4 text-sm text-amber-700">Esta convocatoria todavía no tiene tres candidatos elegibles. Puedes revisar las evaluaciones y volver más adelante.</p> : null}<div className="mt-5 space-y-3">{candidates.map((candidate) => { const checked = selected.includes(candidate.id); return <button key={candidate.id} type="button" onClick={() => toggleCandidate(candidate.id)} className={`flex w-full items-center justify-between rounded-xl border p-4 text-left transition ${checked ? "border-[var(--ucb-purple)] bg-purple-50" : "border-gray-100 hover:border-purple-200"}`}><div className="flex items-center gap-3"><span className={`flex h-5 w-5 items-center justify-center rounded border text-xs ${checked ? "border-[var(--ucb-purple)] bg-[var(--ucb-purple)] text-white" : "border-gray-300"}`}>{checked ? "✓" : ""}</span><div><p className="font-semibold text-gray-800">{candidate.candidateName}</p><p className="mt-1 text-xs text-gray-400">Evaluación {candidate.id} · Postulación {candidate.postulationId}</p></div></div><div className="text-right"><p className="font-bold text-[var(--ucb-purple)]">{candidate.totalScore.toFixed(1)} pts</p><p className="text-xs text-gray-400">Puesto {candidate.rank ?? "—"}</p></div></button>; })}</div></section><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">3. Justificación</h2><textarea value={justification} onChange={(event) => setJustification(event.target.value)} rows={5} placeholder="Explica los criterios administrativos utilizados para conformar esta terna..." className="mt-4 w-full rounded-xl border border-gray-200 px-3 py-2.5 text-sm" /></section></div><aside className="h-fit rounded-2xl border border-gray-100 bg-white p-6 shadow-sm xl:sticky xl:top-20"><h2 className="font-bold text-gray-900">Resumen</h2><p className="mt-1 text-xs text-gray-400">Verifica la selección antes de guardar.</p><div className="mt-5 space-y-3">{selectedCandidates.map((candidate, index) => <div key={candidate.id} className="flex gap-3 rounded-xl bg-gray-50 p-3"><span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-purple-100 text-xs font-bold text-purple-700">{index + 1}</span><div><p className="text-sm font-semibold text-gray-800">{candidate.candidateName}</p><p className="mt-1 text-xs text-gray-400">{candidate.totalScore.toFixed(1)} puntos</p></div></div>)}{selectedCandidates.length === 0 ? <p className="py-6 text-center text-sm text-gray-400">Aún no seleccionaste integrantes.</p> : null}</div><div className="mt-6 space-y-3 border-t border-gray-100 pt-5"><Button fullWidth variant="secondary" disabled={selected.length !== 3 || !name.trim() || !justification.trim()} loading={saving} onClick={() => void create("draft")}>Guardar borrador</Button><Button fullWidth disabled={selected.length !== 3 || !name.trim() || !justification.trim()} loading={saving} onClick={() => void create("submitted")}>Crear y enviar a revisión</Button></div></aside></div> : null}</div></AppShell>;
}
