"use client";

import { useCallback, useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import { Button, ConfirmDialog, ErrorState, Modal, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { Trio, TrioSummary } from "@/types";
import { downloadTrioPdf } from "@/lib/trio-pdf";

const STATUS_LABELS: Record<Trio["status"], string> = { draft: "Borrador", submitted: "En revisión", approved: "Aprobada", observed: "Observada", active: "Activa", inactive: "Inactiva" };
const STATUS_STYLES: Record<Trio["status"], string> = { draft: "bg-gray-100 text-gray-700", submitted: "bg-blue-50 text-blue-700", approved: "bg-green-50 text-green-700", observed: "bg-amber-50 text-amber-700", active: "bg-green-50 text-green-700", inactive: "bg-gray-100 text-gray-600" };

export default function TrioReviewPage() { return <RequireAuth><TrioReviewContent /></RequireAuth>; }

function TrioReviewContent() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [trio, setTrio] = useState<Trio | null>(null);
  const [summary, setSummary] = useState<TrioSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [error, setError] = useState("");
  const [observationOpen, setObservationOpen] = useState(false);
  const [reviewOpen, setReviewOpen] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const [response, summaryResponse] = await Promise.all([
        fetch(`/api/trios/${params.id}`, { cache: "no-store" }),
        fetch(`/api/trios/${params.id}/summary`, { cache: "no-store" }),
      ]);
      const data = (await response.json()) as { trio?: Trio; message?: string };
      const summaryData = (await summaryResponse.json()) as { summary?: TrioSummary; message?: string };
      if (!response.ok || !data.trio) throw new Error(data.message ?? "No fue posible cargar la terna.");
      if (!summaryResponse.ok || !summaryData.summary) throw new Error(summaryData.message ?? "No fue posible calcular el resumen.");
      setTrio(data.trio);
      setSummary(summaryData.summary);
    } catch (loadError) { setError(loadError instanceof Error ? loadError.message : "No fue posible cargar la terna."); }
    finally { setLoading(false); }
  }, [params.id]);
  useEffect(() => { void load(); }, [load]);

  async function addObservation(text: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/trios/${params.id}/observations`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ text, author: user?.fullName }) });
      const data = (await response.json()) as { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible registrar la observación.");
      await load(); setObservationOpen(false); setToast({ type: "success", text: "Observación registrada." });
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible guardar." }); }
    finally { setSaving(false); }
  }

  async function review(decision: "approved" | "observed", comment: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/trios/${params.id}/review`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ decision, comment, author: user?.fullName }) });
      const data = (await response.json()) as { trio?: Trio; message?: string };
      if (!response.ok || !data.trio) throw new Error(data.message ?? "No fue posible registrar la decisión.");
      setTrio(data.trio); setReviewOpen(false); setToast({ type: "success", text: decision === "approved" ? "Terna aprobada." : "Terna observada y devuelta para ajustes." });
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible registrar la decisión." }); }
    finally { setSaving(false); }
  }

  async function deleteTrio() {
    setSaving(true);
    try {
      const response = await fetch(`/api/trios/${params.id}`, { method: "DELETE" });
      const data = response.status === 204 ? null : await response.json() as { message?: string };
      if (!response.ok) throw new Error(data?.message ?? "No fue posible eliminar la terna.");
      router.push("/home/trios");
    } catch (deleteError) {
      setDeleteOpen(false);
      setToast({ type: "error", text: deleteError instanceof Error ? deleteError.message : "No fue posible eliminar la terna." });
      setSaving(false);
    }
  }

  async function downloadPdf() {
    setDownloading(true);
    try {
      await downloadTrioPdf(params.id);
      setToast({ type: "success", text: "PDF de la terna descargado correctamente." });
    } catch (downloadError) {
      setToast({ type: "error", text: downloadError instanceof Error ? downloadError.message : "No fue posible descargar el PDF." });
    } finally {
      setDownloading(false);
    }
  }

  if (!user) return null;
  return <AppShell user={user} pageTitle="Revisión de terna"><Toast message={toast} onClose={() => setToast(null)} /><div className="mx-auto max-w-6xl"><button type="button" onClick={() => router.push("/home/trios")} className="mb-4 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a ternas</button>{loading ? <TableSkeleton rows={7} /> : null}{!loading && error ? <ErrorState message={error} onRetry={load} /> : null}{!loading && trio ? <><header className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div className="flex flex-col justify-between gap-5 lg:flex-row lg:items-start"><div><div className="flex flex-wrap items-center gap-3"><StatusBadge status={trio.status} /><span className="text-xs font-semibold text-gray-400">Versión {trio.version ?? 1}</span></div><h1 className="mt-3 text-2xl font-bold text-gray-900">{trio.name}</h1><p className="mt-1 text-sm text-gray-500">{trio.convocatoryTitle}</p></div><div className="flex flex-wrap gap-3"><Button variant="secondary" loading={downloading} onClick={() => void downloadPdf()}>Descargar PDF</Button>{canWrite ? <><Button variant="danger" onClick={() => setDeleteOpen(true)}>Eliminar terna</Button><Button variant="secondary" onClick={() => setObservationOpen(true)}>Agregar observación</Button>{trio.status === "submitted" ? <Button onClick={() => setReviewOpen(true)}>Registrar decisión</Button> : null}</> : null}</div></div></header><div className="mt-5 grid grid-cols-1 gap-5 lg:grid-cols-3"><main className="space-y-5 lg:col-span-2">{summary ? <TrioSummaryCard summary={summary} /> : null}<section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Integrantes propuestos</h2><p className="mt-1 text-sm text-gray-500">La posición se define por el cumplimiento de requisitos. La completitud del perfil se muestra como información complementaria.</p><div className="mt-5 space-y-3">{(trio.members ?? []).map((member, index) => <article key={member.evaluationId} className="rounded-xl border border-gray-100 p-4"><div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center"><div className="flex items-center gap-4"><span className="flex h-10 w-10 items-center justify-center rounded-full bg-purple-100 text-sm font-bold text-purple-700">{index + 1}</span><div><h3 className="font-semibold text-gray-900">{member.candidateName}</h3><p className="mt-1 text-xs text-gray-400">Postulación {member.postulationId}</p></div></div><div className="flex gap-5 text-right"><div><p className="text-xs text-gray-400">Requisitos</p><p className="font-bold text-[var(--ucb-purple)]">{member.requirementCompliancePercentage.toFixed(1)}%</p></div><div><p className="text-xs text-gray-400">Perfil</p><p className="font-bold text-gray-700">{member.profileCompletionPercentage.toFixed(1)}%</p></div><div><p className="text-xs text-gray-400">Puesto</p><p className="font-bold text-gray-700">{member.rank ?? "—"}</p></div></div></div><div className="mt-4 rounded-xl bg-gray-50 p-4"><p className="text-xs font-semibold uppercase text-gray-400">Justificación de selección</p><p className="mt-2 whitespace-pre-line text-sm leading-6 text-gray-600">{member.justification || "Sin justificación registrada."}</p></div></article>)}</div></section><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Observaciones del comité</h2>{(trio.observations?.length ?? 0) === 0 ? <p className="mt-5 rounded-xl bg-gray-50 p-5 text-center text-sm text-gray-400">Todavía no se registraron observaciones.</p> : <div className="mt-5 space-y-3">{trio.observations?.map((observation) => <article key={observation.id} className="rounded-xl border border-gray-100 p-4"><p className="text-sm leading-6 text-gray-600">{observation.text}</p><p className="mt-2 text-xs text-gray-400">{observation.author} · {new Date(observation.createdAt).toLocaleString("es-BO")}</p></article>)}</div>}</section></main><aside className="h-fit rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Historial</h2><ol className="mt-5 space-y-1">{trio.timeline?.map((event, index) => <li key={event.id} className="flex gap-3"><div className="flex flex-col items-center"><span className="mt-1 h-2.5 w-2.5 rounded-full bg-[var(--ucb-purple)]" />{index < (trio.timeline?.length ?? 0) - 1 ? <span className="min-h-14 w-px flex-1 bg-gray-200" /> : null}</div><div className="pb-5"><p className="text-sm font-semibold text-gray-800">{event.title}</p><p className="mt-1 text-xs leading-5 text-gray-500">{event.description}</p><p className="mt-1 text-[11px] text-gray-400">{event.author} · {new Date(event.timestamp).toLocaleString("es-BO")}</p></div></li>)}</ol></aside></div></> : null}</div>{canWrite && observationOpen ? <ObservationModal saving={saving} onClose={() => setObservationOpen(false)} onSubmit={addObservation} /> : null}{canWrite && reviewOpen ? <ReviewModal saving={saving} onClose={() => setReviewOpen(false)} onSubmit={review} /> : null}{canWrite ? <ConfirmDialog open={deleteOpen} title="Eliminar terna" message={`Se eliminará “${trio?.name ?? "esta terna"}” junto con sus resultados y observaciones. Los integrantes volverán a estar preseleccionados si no pertenecen a otra terna. Esta acción no se puede deshacer.`} confirmLabel="Eliminar terna" danger loading={saving} onClose={() => !saving && setDeleteOpen(false)} onConfirm={() => void deleteTrio()} /> : null}</AppShell>;
}

function TrioSummaryCard({ summary }: { summary: TrioSummary }) {
  const metric = (label: string, value: string) => <div className="rounded-xl bg-gray-50 p-4"><p className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</p><p className="mt-1 text-xl font-bold text-gray-900">{value}</p></div>;
  return <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div><h2 className="font-bold text-gray-900">Resumen de cumplimiento de requisitos</h2><p className="mt-1 text-sm text-gray-500">Los porcentajes se calculan únicamente con las condiciones declaradas en la convocatoria.</p></div><div className="mt-5 grid grid-cols-2 gap-3 sm:grid-cols-4">{metric("Promedio", `${summary.averageCompliance.toFixed(1)}%`)}{metric("Mayor", `${summary.highestCompliance.toFixed(1)}%`)}{metric("Menor", `${summary.lowestCompliance.toFixed(1)}%`)}{metric("Integrantes", `${summary.memberCount}`)}</div><p className="mt-5 rounded-xl bg-purple-50/60 p-4 text-sm leading-6 text-gray-700">{summary.narrative}</p><div className="mt-5 border-t border-gray-100 pt-4"><h3 className="text-sm font-bold text-gray-800">Cumplimiento por integrante</h3><div className="mt-3 space-y-2">{summary.members.map((member) => <div key={member.postulationId} className="flex items-center justify-between gap-3 rounded-xl border border-gray-100 p-3 text-sm"><span className="font-semibold text-gray-800">{member.candidateName}</span><span className="font-bold text-[var(--ucb-purple)]">{member.compliance.toFixed(1)}%</span></div>)}</div></div></section>;
}

function ObservationModal({ saving, onClose, onSubmit }: { saving: boolean; onClose: () => void; onSubmit: (text: string) => Promise<void> }) { const [text, setText] = useState(""); return <Modal open title="Agregar observación" description="La observación quedará separada del puntaje y vinculada al usuario." onClose={() => !saving && onClose()}><form onSubmit={(event) => { event.preventDefault(); if (text.trim()) void onSubmit(text.trim()); }}><textarea autoFocus rows={5} value={text} onChange={(event) => setText(event.target.value)} className="w-full rounded-xl border border-gray-200 px-3 py-2.5 text-sm" placeholder="Escribe la observación del comité..." /><div className="mt-5 flex justify-end gap-3"><Button type="button" variant="ghost" disabled={saving} onClick={onClose}>Cancelar</Button><Button type="submit" loading={saving} disabled={!text.trim()}>Guardar observación</Button></div></form></Modal>; }

function ReviewModal({ saving, onClose, onSubmit }: { saving: boolean; onClose: () => void; onSubmit: (decision: "approved" | "observed", comment: string) => Promise<void> }) { const [decision, setDecision] = useState<"approved" | "observed">("approved"); const [comment, setComment] = useState(""); return <Modal open title="Registrar decisión del comité" description="La decisión quedará registrada en el historial de la terna." onClose={() => !saving && onClose()}><form onSubmit={(event) => { event.preventDefault(); if (decision === "approved" || comment.trim()) void onSubmit(decision, comment.trim()); }} className="space-y-5"><div className="grid grid-cols-2 gap-3"><button type="button" onClick={() => setDecision("approved")} className={`rounded-xl border p-4 text-left ${decision === "approved" ? "border-green-400 bg-green-50" : "border-gray-200"}`}><span className="font-semibold text-gray-800">Aprobar</span><p className="mt-1 text-xs text-gray-500">La terna queda aceptada.</p></button><button type="button" onClick={() => setDecision("observed")} className={`rounded-xl border p-4 text-left ${decision === "observed" ? "border-amber-400 bg-amber-50" : "border-gray-200"}`}><span className="font-semibold text-gray-800">Observar</span><p className="mt-1 text-xs text-gray-500">Solicita ajustes al analista.</p></button></div><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase text-gray-600">Comentario {decision === "observed" ? "*" : "opcional"}</span><textarea rows={4} value={comment} onChange={(event) => setComment(event.target.value)} className="rounded-xl border border-gray-200 px-3 py-2.5 text-sm" placeholder="Fundamenta la decisión..." /></label><div className="flex justify-end gap-3 border-t border-gray-100 pt-5"><Button type="button" variant="ghost" disabled={saving} onClick={onClose}>Cancelar</Button><Button type="submit" loading={saving} disabled={decision === "observed" && !comment.trim()}>Confirmar decisión</Button></div></form></Modal>; }
function StatusBadge({ status }: { status: Trio["status"] }) { return <span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATUS_STYLES[status]}`}>{STATUS_LABELS[status]}</span>; }
