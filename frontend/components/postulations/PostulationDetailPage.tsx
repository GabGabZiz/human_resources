"use client";

import { useCallback, useEffect, useState } from "react";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import { Button, ConfirmDialog, ErrorState, Modal, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { formatApiDateForDisplay } from "@/lib/dates";
import {
  getAvailablePostulationStates,
  POSTULATION_STATE_LABELS as STATE_LABELS,
} from "@/lib/postulation-states";
import { Postulation, PostulationState, PostulationTag } from "@/types";

const FLOW_STAGES = ["Recepción", "Revisión", "Evaluación", "Terna", "Decisión"];
const STATE_PROGRESS: Record<PostulationState, number> = {
  received: 0,
  in_review: 1,
  observed: 1,
  preselected: 2,
  in_trio: 3,
  approved: 4,
  rejected: 4,
  closed: 4,
};

export default function PostulationDetailPage() {
  return <RequireAuth><PostulationDetailContent /></RequireAuth>;
}

function PostulationDetailContent() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const searchParams = useSearchParams();
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [postulation, setPostulation] = useState<Postulation | null>(null);
  const [availableTags, setAvailableTags] = useState<PostulationTag[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const [transitionOpen, setTransitionOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [postulationResponse, tagResponse] = await Promise.all([
        fetch(`/api/postulations/${params.id}`, { cache: "no-store" }),
        fetch("/api/tags", { cache: "no-store" }),
      ]);
      const postulationData = (await postulationResponse.json()) as { postulation?: Postulation; message?: string };
      const tagData = (await tagResponse.json()) as { tags?: PostulationTag[]; message?: string };
      if (!postulationResponse.ok || !postulationData.postulation) throw new Error(postulationData.message ?? "No fue posible cargar la postulación.");
      if (!tagResponse.ok) throw new Error(tagData.message ?? "No fue posible cargar las etiquetas.");
      setPostulation(postulationData.postulation);
      setAvailableTags(tagData.tags ?? []);
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar la postulación.");
    } finally {
      setLoading(false);
    }
  }, [params.id]);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => {
    if (canWrite && searchParams.get("action") === "stage") setTransitionOpen(true);
  }, [canWrite, searchParams]);

  async function updateMetadata(rulesScore: number | null, observations: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ rulesScore, observations }),
      });
      const data = (await response.json()) as { postulation?: Postulation; message?: string };
      if (!response.ok || !data.postulation) throw new Error(data.message ?? "No fue posible guardar los cambios.");
      setPostulation(data.postulation);
      setToast({ type: "success", text: "Datos de la postulación actualizados." });
    } catch (saveError) {
      setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible guardar." });
    } finally {
      setSaving(false);
    }
  }

  async function transition(state: PostulationState, motive: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}/transition`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ state, motive }),
      });
      const data = (await response.json()) as { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cambiar el estado.");
      setTransitionOpen(false);
      await load();
      setToast({ type: "success", text: `Postulación movida a ${STATE_LABELS[state]}.` });
    } catch (transitionError) {
      setToast({ type: "error", text: transitionError instanceof Error ? transitionError.message : "No fue posible cambiar el estado." });
    } finally {
      setSaving(false);
    }
  }

  async function assignTag(tagId: string) {
    const response = await fetch(`/api/postulations/${params.id}/tags`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ tagId }),
    });
    const data = (await response.json()) as { message?: string };
    if (!response.ok) throw new Error(data.message ?? "No fue posible asignar la etiqueta.");
  }

  async function addTag(name: string) {
    setSaving(true);
    try {
      const existing = availableTags.find((tag) => tag.name.localeCompare(name, "es", { sensitivity: "accent" }) === 0);
      let tagId = existing?.id;
      if (!tagId) {
        const response = await fetch("/api/tags", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ name, colorHex: "#6D28D9" }),
        });
        const data = (await response.json()) as { tag?: PostulationTag; message?: string };
        if (!response.ok || !data.tag) throw new Error(data.message ?? "No fue posible crear la etiqueta.");
        tagId = data.tag.id;
      }
      await assignTag(tagId);
      await load();
      setToast({ type: "success", text: "Etiqueta asignada." });
    } catch (tagError) {
      setToast({ type: "error", text: tagError instanceof Error ? tagError.message : "No fue posible asignar la etiqueta." });
    } finally {
      setSaving(false);
    }
  }

  async function removeTag(tagId: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}/tags/${tagId}`, { method: "DELETE" });
      if (!response.ok) {
        const data = (await response.json()) as { message?: string };
        throw new Error(data.message ?? "No fue posible retirar la etiqueta.");
      }
      await load();
      setToast({ type: "success", text: "Etiqueta retirada." });
    } catch (tagError) {
      setToast({ type: "error", text: tagError instanceof Error ? tagError.message : "No fue posible retirar la etiqueta." });
    } finally {
      setSaving(false);
    }
  }

  async function deletePostulation() {
    setDeleting(true);
    try {
      const response = await fetch(`/api/postulations/${params.id}`, { method: "DELETE" });
      const data = response.status === 204
        ? null
        : (await response.json()) as { message?: string };
      if (!response.ok) {
        throw new Error(data?.message ?? "No fue posible eliminar la postulación.");
      }
      setDeleteOpen(false);
      router.push("/home/postulations");
    } catch (deleteError) {
      setToast({
        type: "error",
        text: deleteError instanceof Error
          ? deleteError.message
          : "No fue posible eliminar la postulación.",
      });
    } finally {
      setDeleting(false);
    }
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
                <div>
                  <div className="flex flex-wrap items-center gap-2"><StateBadge state={postulation.state} />{postulation.tagAssignments.map((tag) => <span key={tag.id} className="rounded-full px-3 py-1 text-xs font-semibold" style={{ backgroundColor: `${tag.colorHex}18`, color: tag.colorHex }}>{tag.name}</span>)}</div>
                  <h1 className="mt-3 text-2xl font-bold text-gray-900">{postulation.candidateName}</h1>
                  <p className="mt-1 text-sm text-gray-500">{postulation.convocatoryTitle}</p>
                  <p className="mt-2 text-xs text-gray-400">Postulación {postulation.id} · CV versión {postulation.resumeVersion} · {formatApiDateForDisplay(postulation.applicationDate)}</p>
                </div>
                <div className="flex flex-wrap gap-3">
                  <Button variant="ghost" onClick={() => router.push(`/home/candidates/${postulation.candidateId}`)}>Ver candidato</Button>
                  {canWrite ? <><Button variant="danger" onClick={() => setDeleteOpen(true)}>Eliminar postulación</Button><Button onClick={() => setTransitionOpen(true)}>Cambiar estado</Button></> : null}
                </div>
              </div>
              <FlowProgress state={postulation.state} />
            </header>

            <div className="mt-5 grid grid-cols-1 gap-5 xl:grid-cols-3">
              <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm xl:col-span-2">
                <h2 className="font-bold text-gray-900">Historial de estados</h2>
                <p className="mt-1 text-sm text-gray-500">Transiciones persistidas por el backend.</p>
                <ol className="mt-6 space-y-1">{postulation.timeline.map((event, index) => <li key={event.id} className="flex gap-4"><div className="flex flex-col items-center"><span className={`mt-1 h-3 w-3 rounded-full ${event.type === "stage_change" ? "bg-[var(--ucb-purple)]" : "bg-gray-300"}`} />{index < postulation.timeline.length - 1 ? <span className="min-h-16 w-px flex-1 bg-gray-200" /> : null}</div><div className="pb-6"><div className="flex flex-wrap items-center gap-2"><p className="text-sm font-semibold text-gray-800">{event.title}</p>{event.toState ? <span className="text-xs font-medium text-purple-600">{STATE_LABELS[event.toState]}</span> : null}</div><p className="mt-1 text-sm text-gray-500">{event.description}</p><p className="mt-2 text-xs text-gray-400">{new Date(event.timestamp).toLocaleString("es-BO")}</p></div></li>)}</ol>
              </section>

              <aside className="space-y-5">
                {canWrite ? <MetadataCard key={`${postulation.id}-${postulation.rulesScore}-${postulation.observations}`} postulation={postulation} saving={saving} onSave={updateMetadata} /> : <MetadataReadOnly postulation={postulation} />}
                {canWrite ? <TagsCard assigned={postulation.tagAssignments} available={availableTags} saving={saving} onAdd={addTag} onRemove={removeTag} /> : <TagsReadOnly assigned={postulation.tagAssignments} />}
              </aside>
            </div>
          </>
        ) : null}
      </div>
      {canWrite && postulation && transitionOpen ? <TransitionModal open current={postulation.state} saving={saving} onClose={() => setTransitionOpen(false)} onSubmit={transition} /> : null}
      {canWrite ? <ConfirmDialog
        open={deleteOpen}
        title="Eliminar postulación"
        message={postulation
          ? `Se eliminará la postulación de ${postulation.candidateName} en “${postulation.convocatoryTitle}”. Esta acción no se puede deshacer.`
          : ""}
        confirmLabel="Eliminar"
        danger
        loading={deleting}
        onConfirm={() => void deletePostulation()}
        onClose={() => { if (!deleting) setDeleteOpen(false); }}
      /> : null}
    </AppShell>
  );
}

function FlowProgress({ state }: { state: PostulationState }) {
  const currentIndex = STATE_PROGRESS[state];
  return <div className="mt-7 grid grid-cols-5 gap-1" aria-label={`Estado actual: ${STATE_LABELS[state]}`}>{FLOW_STAGES.map((label, index) => <div key={label} className="min-w-0"><div className={`h-2 rounded-full ${index <= currentIndex ? "bg-[var(--ucb-purple)]" : "bg-gray-100"}`} /><p className={`mt-2 truncate text-[11px] font-semibold ${index === currentIndex ? "text-[var(--ucb-purple)]" : "text-gray-400"}`}>{label}</p></div>)}</div>;
}

function StateBadge({ state }: { state: PostulationState }) {
  const style = state === "approved" ? "bg-green-50 text-green-700" : state === "rejected" || state === "closed" ? "bg-red-50 text-red-700" : state === "observed" ? "bg-amber-50 text-amber-700" : "bg-purple-50 text-purple-700";
  return <span className={`rounded-full px-3 py-1 text-xs font-bold ${style}`}>{STATE_LABELS[state]}</span>;
}

function MetadataCard({ postulation, saving, onSave }: { postulation: Postulation; saving: boolean; onSave: (score: number | null, observations: string) => Promise<void> }) {
  const [score, setScore] = useState(postulation.rulesScore === null ? "" : String(postulation.rulesScore));
  const [observations, setObservations] = useState(postulation.observations);
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><h2 className="font-bold text-gray-900">Datos de seguimiento</h2><div className="mt-4 space-y-4"><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-500">Puntaje de reglas</span><input type="number" min="0" step="0.01" value={score} onChange={(event) => setScore(event.target.value)} className="rounded-lg border border-gray-200 px-3 py-2 text-sm" placeholder="Sin puntaje" /></label><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-500">Observaciones</span><textarea rows={4} maxLength={10000} value={observations} onChange={(event) => setObservations(event.target.value)} className="rounded-lg border border-gray-200 px-3 py-2 text-sm" /></label><Button size="sm" loading={saving} onClick={() => void onSave(score === "" ? null : Number(score), observations)}>Guardar cambios</Button></div></section>;
}

function MetadataReadOnly({ postulation }: { postulation: Postulation }) {
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><h2 className="font-bold text-gray-900">Datos de seguimiento</h2><dl className="mt-4 space-y-4"><div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-500">Puntaje de reglas</dt><dd className="mt-1 text-sm text-gray-700">{postulation.rulesScore ?? "Sin puntaje"}</dd></div><div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-500">Observaciones</dt><dd className="mt-1 whitespace-pre-line text-sm leading-6 text-gray-700">{postulation.observations || "Sin observaciones"}</dd></div></dl></section>;
}

function TagsCard({ assigned, available, saving, onAdd, onRemove }: { assigned: PostulationTag[]; available: PostulationTag[]; saving: boolean; onAdd: (name: string) => Promise<void>; onRemove: (id: string) => Promise<void> }) {
  const [value, setValue] = useState("");
  const suggestions = available.filter((tag) => !assigned.some((item) => item.id === tag.id));
  function add() { const name = value.trim(); if (name) { void onAdd(name); setValue(""); } }
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><h2 className="font-bold text-gray-900">Etiquetas</h2><div className="mt-3 flex flex-wrap gap-2">{assigned.length === 0 ? <span className="text-xs text-gray-400">Sin etiquetas asignadas.</span> : assigned.map((tag) => <button key={tag.id} type="button" disabled={saving} title="Quitar etiqueta" onClick={() => void onRemove(tag.id)} className="rounded-full px-3 py-1 text-xs font-semibold" style={{ backgroundColor: `${tag.colorHex}18`, color: tag.colorHex }}>{tag.name} ×</button>)}</div><div className="mt-4 flex gap-2"><input list="available-postulation-tags" value={value} onChange={(event) => setValue(event.target.value)} onKeyDown={(event) => { if (event.key === "Enter") { event.preventDefault(); add(); } }} placeholder="Selecciona o crea una etiqueta" className="min-w-0 flex-1 rounded-lg border border-gray-200 px-3 py-2 text-sm" /><datalist id="available-postulation-tags">{suggestions.map((tag) => <option key={tag.id} value={tag.name} />)}</datalist><Button size="sm" variant="secondary" disabled={saving || !value.trim()} onClick={add}>Agregar</Button></div></section>;
}

function TagsReadOnly({ assigned }: { assigned: PostulationTag[] }) {
  return <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><h2 className="font-bold text-gray-900">Etiquetas</h2><div className="mt-3 flex flex-wrap gap-2">{assigned.length === 0 ? <span className="text-xs text-gray-400">Sin etiquetas asignadas.</span> : assigned.map((tag) => <span key={tag.id} className="rounded-full px-3 py-1 text-xs font-semibold" style={{ backgroundColor: `${tag.colorHex}18`, color: tag.colorHex }}>{tag.name}</span>)}</div></section>;
}

function TransitionModal({ open, current, saving, onClose, onSubmit }: { open: boolean; current: PostulationState; saving: boolean; onClose: () => void; onSubmit: (state: PostulationState, motive: string) => Promise<void> }) {
  const choices = getAvailablePostulationStates(current);
  const [state, setState] = useState<PostulationState>(choices[0] ?? current);
  const [motive, setMotive] = useState("");
  const motiveRequired = state === "observed" || state === "rejected" || state === "closed" || current === "rejected";
  return <Modal open={open} title="Cambiar estado" description={`Estado actual: ${STATE_LABELS[current]}.`} onClose={() => !saving && onClose()}>{choices.length === 0 ? <div className="space-y-5"><p className="rounded-xl bg-gray-50 p-4 text-sm text-gray-600">La postulación está cerrada y no admite nuevas transiciones.</p><div className="flex justify-end"><Button type="button" variant="ghost" onClick={onClose}>Cerrar</Button></div></div> : <form onSubmit={(event) => { event.preventDefault(); if (!motiveRequired || motive.trim()) void onSubmit(state, motive); }} className="space-y-5"><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Nuevo estado</span><select value={state} onChange={(event) => setState(event.target.value as PostulationState)} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm">{choices.map((value) => <option key={value} value={value}>{STATE_LABELS[value]}</option>)}</select><span className="text-xs text-gray-400">Solo se muestran las transiciones permitidas desde el estado actual.</span></label><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Motivo {motiveRequired ? "*" : ""}</span><textarea required={motiveRequired} value={motive} maxLength={10000} onChange={(event) => setMotive(event.target.value)} rows={4} placeholder="Describe brevemente el motivo del cambio..." className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm" /></label><div className="flex justify-end gap-3 border-t border-gray-100 pt-5"><Button type="button" variant="ghost" onClick={onClose} disabled={saving}>Cancelar</Button><Button type="submit" loading={saving} disabled={motiveRequired && !motive.trim()}>Confirmar cambio</Button></div></form>}</Modal>;
}
