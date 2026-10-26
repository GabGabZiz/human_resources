"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import { Button, ErrorState, Modal, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { Postulation, PostulationRequirement, PostulationStage } from "@/types";

const STAGES: PostulationStage[] = ["reception", "review", "evaluation", "shortlist", "decision"];
const STAGE_LABELS: Record<PostulationStage, string> = { reception: "Recepción", review: "Revisión", evaluation: "Evaluación", shortlist: "Preselección", decision: "Decisión" };
const NEXT_STAGES: Record<PostulationStage, PostulationStage[]> = { reception: ["review"], review: ["reception", "evaluation"], evaluation: ["review", "shortlist"], shortlist: ["evaluation", "decision"], decision: ["shortlist"] };
const RESPONSIBLES = ["Ana Belén Vargas", "Marco Antonio Rojas", "Lucía Fernández"];

export default function PostulationDetailPage() {
  return <RequireAuth><PostulationDetailContent /></RequireAuth>;
}

function PostulationDetailContent() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const searchParams = useSearchParams();
  const { user } = useAuth();
  const [postulation, setPostulation] = useState<Postulation | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const [transitionOpen, setTransitionOpen] = useState(searchParams.get("action") === "stage");
  const [commentOpen, setCommentOpen] = useState(false);

  const load = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const response = await fetch(`/api/postulations/${params.id}`, { cache: "no-store" });
      const data = (await response.json()) as { postulation?: Postulation; message?: string };
      if (!response.ok || !data.postulation) throw new Error(data.message ?? "No fue posible cargar la postulación.");
      setPostulation(data.postulation);
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar la postulación.");
    } finally { setLoading(false); }
  }, [params.id]);

  useEffect(() => { void load(); }, [load]);

  const requirementProgress = useMemo(() => {
    if (!postulation?.requirements.length) return 0;
    return Math.round((postulation.requirements.filter((item) => item.status === "met").length / postulation.requirements.length) * 100);
  }, [postulation]);

  async function update(updates: Partial<Pick<Postulation, "assignedTo" | "tags" | "requirements" | "status">>, successMessage: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ ...updates, author: user?.fullName }) });
      const data = (await response.json()) as { postulation?: Postulation; message?: string };
      if (!response.ok || !data.postulation) throw new Error(data.message ?? "No fue posible guardar los cambios.");
      setPostulation(data.postulation); setToast({ type: "success", text: successMessage });
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible guardar." }); }
    finally { setSaving(false); }
  }

  async function transition(stage: PostulationStage, comment: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}/transition`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ stage, comment, author: user?.fullName }) });
      const data = (await response.json()) as { postulation?: Postulation; message?: string };
      if (!response.ok || !data.postulation) throw new Error(data.message ?? "No fue posible cambiar la etapa.");
      setPostulation(data.postulation); setTransitionOpen(false); setToast({ type: "success", text: `Postulación movida a ${STAGE_LABELS[stage]}.` });
    } catch (transitionError) { setToast({ type: "error", text: transitionError instanceof Error ? transitionError.message : "No fue posible cambiar la etapa." }); }
    finally { setSaving(false); }
  }

  async function addComment(comment: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}/comments`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ comment, author: user?.fullName }) });
      const data = (await response.json()) as { postulation?: Postulation; message?: string };
      if (!response.ok || !data.postulation) throw new Error(data.message ?? "No fue posible agregar el comentario.");
      setPostulation(data.postulation); setCommentOpen(false); setToast({ type: "success", text: "Comentario agregado al historial." });
    } catch (commentError) { setToast({ type: "error", text: commentError instanceof Error ? commentError.message : "No fue posible comentar." }); }
    finally { setSaving(false); }
  }

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Detalle de postulación">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <button type="button" onClick={() => router.push("/home/postulations")} className="mb-4 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a postulaciones</button>
        {loading ? <TableSkeleton rows={7} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={load} /> : null}
        {!loading && postulation ? (
          <>
            <header className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
              <div className="flex flex-col justify-between gap-5 lg:flex-row lg:items-start">
                <div><div className="flex flex-wrap items-center gap-2"><StageBadge stage={postulation.stage} />{postulation.tags.map((tag) => <span key={tag} className="rounded-full bg-gray-100 px-3 py-1 text-xs font-semibold text-gray-600">{tag}</span>)}</div><h1 className="mt-3 text-2xl font-bold text-gray-900">{postulation.candidateName}</h1><p className="mt-1 text-sm text-gray-500">{postulation.convocatoryTitle}</p><p className="mt-2 text-xs text-gray-400">Postulación {postulation.id} · {new Date(postulation.applicationDate).toLocaleDateString("es-BO")}</p></div>
                <div className="flex flex-wrap gap-3"><Button variant="ghost" onClick={() => router.push(`/home/evaluations?postulation=${postulation.id}`)}>Evaluar candidato</Button><Button variant="secondary" onClick={() => setCommentOpen(true)}>Agregar comentario</Button><Button onClick={() => setTransitionOpen(true)}>Cambiar etapa</Button></div>
              </div>
              <StageProgress current={postulation.stage} />
            </header>

            <div className="mt-5 grid grid-cols-1 gap-5 xl:grid-cols-3">
              <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm xl:col-span-2">
                <h2 className="font-bold text-gray-900">Historial de la postulación</h2><p className="mt-1 text-sm text-gray-500">Registro auditable de cambios y comentarios.</p>
                <ol className="mt-6 space-y-1">{postulation.timeline.map((event, index) => <li key={event.id} className="flex gap-4"><div className="flex flex-col items-center"><span className={`mt-1 h-3 w-3 rounded-full ${event.type === "stage_change" ? "bg-[var(--ucb-purple)]" : "bg-gray-300"}`} />{index < postulation.timeline.length - 1 ? <span className="min-h-16 w-px flex-1 bg-gray-200" /> : null}</div><div className="pb-6"><div className="flex flex-wrap items-center gap-2"><p className="text-sm font-semibold text-gray-800">{event.title}</p>{event.toStage ? <span className="text-xs font-medium text-purple-600">{STAGE_LABELS[event.toStage]}</span> : null}</div><p className="mt-1 text-sm text-gray-500">{event.description}</p><p className="mt-2 text-xs text-gray-400">{event.author} · {new Date(event.timestamp).toLocaleString("es-BO")}</p></div></li>)}</ol>
              </section>

              <aside className="space-y-5">
                <ResponsibilityCard assignedTo={postulation.assignedTo} saving={saving} onChange={(assignedTo) => void update({ assignedTo }, "Responsable actualizado.")} />
                <RequirementsCard requirements={postulation.requirements} progress={requirementProgress} saving={saving} onChange={(requirements) => void update({ requirements }, "Requisitos actualizados.")} />
                <TagsCard tags={postulation.tags} saving={saving} onChange={(tags) => void update({ tags }, "Etiquetas actualizadas.")} />
              </aside>
            </div>
          </>
        ) : null}
      </div>
      {postulation && transitionOpen ? <TransitionModal open current={postulation.stage} saving={saving} onClose={() => setTransitionOpen(false)} onSubmit={transition} /> : null}
      {commentOpen ? <CommentModal open saving={saving} onClose={() => setCommentOpen(false)} onSubmit={addComment} /> : null}
    </AppShell>
  );
}

function StageProgress({ current }: { current: PostulationStage }) {
  const currentIndex = STAGES.indexOf(current);
  return <div className="mt-7 grid grid-cols-5 gap-1" aria-label={`Etapa actual: ${STAGE_LABELS[current]}`}>{STAGES.map((stage, index) => <div key={stage} className="min-w-0"><div className={`h-2 rounded-full ${index <= currentIndex ? "bg-[var(--ucb-purple)]" : "bg-gray-100"}`} /><p className={`mt-2 truncate text-[11px] font-semibold ${stage === current ? "text-[var(--ucb-purple)]" : "text-gray-400"}`}>{STAGE_LABELS[stage]}</p></div>)}</div>;
}
function StageBadge({ stage }: { stage: PostulationStage }) { return <span className="rounded-full bg-purple-50 px-3 py-1 text-xs font-bold text-purple-700">{STAGE_LABELS[stage]}</span>; }

function ResponsibilityCard({ assignedTo, saving, onChange }: { assignedTo: string; saving: boolean; onChange: (value: string) => void }) {
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><h2 className="font-bold text-gray-900">Responsable</h2><p className="mt-1 text-xs text-gray-400">Persona encargada del seguimiento.</p><select value={assignedTo} disabled={saving} onChange={(event) => onChange(event.target.value)} className="mt-4 w-full rounded-lg border border-gray-200 px-3 py-2.5 text-sm text-gray-700"><option value="">Sin asignar</option>{RESPONSIBLES.map((name) => <option key={name}>{name}</option>)}</select></section>;
}

function RequirementsCard({ requirements, progress, saving, onChange }: { requirements: PostulationRequirement[]; progress: number; saving: boolean; onChange: (value: PostulationRequirement[]) => void }) {
  function changeStatus(id: string, status: PostulationRequirement["status"]) { onChange(requirements.map((item) => item.id === id ? { ...item, status } : item)); }
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><div className="flex items-center justify-between"><h2 className="font-bold text-gray-900">Requisitos</h2><span className="text-xs font-bold text-[var(--ucb-purple)]">{progress}%</span></div><div className="mt-3 h-2 overflow-hidden rounded-full bg-gray-100"><div className="h-full rounded-full bg-[var(--ucb-purple)]" style={{ width: `${progress}%` }} /></div><div className="mt-4 space-y-4">{requirements.map((item) => <div key={item.id}><p className="text-sm font-medium text-gray-700">{item.label}</p>{item.evidence ? <p className="mt-1 truncate text-xs text-gray-400">Evidencia: {item.evidence}</p> : null}<select value={item.status} disabled={saving} onChange={(event) => changeStatus(item.id, event.target.value as PostulationRequirement["status"])} className="mt-2 w-full rounded-lg border border-gray-200 px-2 py-1.5 text-xs"><option value="met">Cumplido</option><option value="pending">Pendiente</option><option value="missing">Faltante</option></select></div>)}</div></section>;
}

function TagsCard({ tags, saving, onChange }: { tags: string[]; saving: boolean; onChange: (tags: string[]) => void }) {
  const [value, setValue] = useState("");
  function add() { const tag = value.trim(); if (tag && !tags.includes(tag)) onChange([...tags, tag]); setValue(""); }
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><h2 className="font-bold text-gray-900">Etiquetas</h2><div className="mt-3 flex flex-wrap gap-2">{tags.map((tag) => <button key={tag} type="button" disabled={saving} title="Quitar etiqueta" onClick={() => onChange(tags.filter((item) => item !== tag))} className="rounded-full bg-gray-100 px-3 py-1 text-xs font-semibold text-gray-600 hover:bg-red-50 hover:text-red-600">{tag} ×</button>)}</div><div className="mt-4 flex gap-2"><input value={value} onChange={(event) => setValue(event.target.value)} onKeyDown={(event) => { if (event.key === "Enter") { event.preventDefault(); add(); } }} placeholder="Nueva etiqueta" className="min-w-0 flex-1 rounded-lg border border-gray-200 px-3 py-2 text-sm" /><Button size="sm" variant="secondary" disabled={saving || !value.trim()} onClick={add}>Agregar</Button></div></section>;
}

function TransitionModal({ open, current, saving, onClose, onSubmit }: { open: boolean; current: PostulationStage; saving: boolean; onClose: () => void; onSubmit: (stage: PostulationStage, comment: string) => Promise<void> }) {
  const choices = NEXT_STAGES[current]; const [stage, setStage] = useState<PostulationStage>(choices[choices.length - 1]); const [comment, setComment] = useState("");
  return <Modal open={open} title="Cambiar etapa" description={`Etapa actual: ${STAGE_LABELS[current]}. Sólo se muestran transiciones válidas.`} onClose={() => !saving && onClose()}><form onSubmit={(event) => { event.preventDefault(); void onSubmit(stage, comment); }} className="space-y-5"><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Nueva etapa</span><select value={stage} onChange={(event) => setStage(event.target.value as PostulationStage)} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm">{choices.map((choice) => <option key={choice} value={choice}>{STAGE_LABELS[choice]}</option>)}</select></label><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Motivo o comentario</span><textarea value={comment} onChange={(event) => setComment(event.target.value)} rows={4} placeholder="Describe brevemente el motivo del cambio..." className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm" /></label><div className="flex justify-end gap-3 border-t border-gray-100 pt-5"><Button type="button" variant="ghost" onClick={onClose} disabled={saving}>Cancelar</Button><Button type="submit" loading={saving}>Confirmar cambio</Button></div></form></Modal>;
}

function CommentModal({ open, saving, onClose, onSubmit }: { open: boolean; saving: boolean; onClose: () => void; onSubmit: (comment: string) => Promise<void> }) {
  const [comment, setComment] = useState("");
  return <Modal open={open} title="Agregar comentario" description="El comentario quedará registrado con tu nombre y fecha." onClose={() => !saving && onClose()}><form onSubmit={(event) => { event.preventDefault(); if (comment.trim()) void onSubmit(comment.trim()); }}><textarea autoFocus value={comment} onChange={(event) => setComment(event.target.value)} rows={5} placeholder="Escribe una observación..." className="w-full rounded-lg border border-gray-200 px-3 py-2.5 text-sm" /><div className="mt-5 flex justify-end gap-3"><Button type="button" variant="ghost" onClick={onClose} disabled={saving}>Cancelar</Button><Button type="submit" disabled={!comment.trim()} loading={saving}>Guardar comentario</Button></div></form></Modal>;
}
