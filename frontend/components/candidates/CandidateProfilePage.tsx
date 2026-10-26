"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { AppShell } from "@/components/layout";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import {
  Button,
  EmptyState,
  ErrorState,
  InputField,
  Modal,
  TableSkeleton,
  Toast,
  ToastMessage,
} from "@/components/ui";
import {
  Candidate,
  CandidateDocument,
  Postulation,
  PostulationsResponse,
} from "@/types";

type Tab = "profile" | "documents" | "postulations" | "activity";

export default function CandidateProfilePage() {
  return (
    <RequireAuth>
      <CandidateProfileContent />
    </RequireAuth>
  );
}

function CandidateProfileContent() {
  const params = useParams<{ id: string }>();
  const searchParams = useSearchParams();
  const router = useRouter();
  const { user } = useAuth();
  const [candidate, setCandidate] = useState<Candidate | null>(null);
  const [postulations, setPostulations] = useState<Postulation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [tab, setTab] = useState<Tab>("profile");
  const [editing, setEditing] = useState(searchParams.get("edit") === "true");
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [candidateResponse, postulationsResponse] = await Promise.all([
        fetch(`/api/candidates/${params.id}`, { cache: "no-store" }),
        fetch("/api/postulations", { cache: "no-store" }),
      ]);
      const candidateData = (await candidateResponse.json()) as {
        candidate?: Candidate;
        message?: string;
      };
      if (!candidateResponse.ok || !candidateData.candidate) {
        throw new Error(candidateData.message ?? "No fue posible cargar el perfil.");
      }
      const postulationsData =
        (await postulationsResponse.json()) as PostulationsResponse;
      setCandidate(candidateData.candidate);
      setPostulations(
        postulationsData.postulations.filter(
          (item) => normalize(item.candidateName) === normalize(candidateData.candidate!.name),
        ),
      );
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar el perfil.");
    } finally {
      setLoading(false);
    }
  }, [params.id]);

  useEffect(() => {
    void load();
  }, [load]);

  const completeness = useMemo(() => {
    if (!candidate) return 0;
    const checks = [candidate.name, candidate.documentNumber, candidate.email, candidate.phone, candidate.address, candidate.education.length, candidate.experience.length, candidate.documents.length, candidate.skills.length];
    return Math.round((checks.filter(Boolean).length / checks.length) * 100);
  }, [candidate]);

  async function updateCandidate(updates: Partial<Candidate>) {
    setSaving(true);
    try {
      const response = await fetch(`/api/candidates/${params.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(updates),
      });
      const data = (await response.json()) as { candidate?: Candidate; message?: string };
      if (!response.ok || !data.candidate) throw new Error(data.message ?? "No fue posible guardar.");
      setCandidate(data.candidate);
      setEditing(false);
      setToast({ type: "success", text: "Perfil actualizado correctamente." });
    } catch (saveError) {
      setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible guardar." });
    } finally {
      setSaving(false);
    }
  }

  async function addDocument(file: File, type: CandidateDocument["type"]) {
    setSaving(true);
    try {
      const response = await fetch(`/api/candidates/${params.id}/documents`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: file.name, type }),
      });
      const data = (await response.json()) as { document?: CandidateDocument; message?: string };
      if (!response.ok || !data.document) throw new Error(data.message ?? "No fue posible adjuntar el documento.");
      setCandidate((current) => current ? { ...current, documents: [data.document!, ...current.documents] } : current);
      setUploading(false);
      setToast({ type: "success", text: "Documento adjuntado correctamente." });
    } catch (uploadError) {
      setToast({ type: "error", text: uploadError instanceof Error ? uploadError.message : "No fue posible adjuntar." });
    } finally {
      setSaving(false);
    }
  }

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Perfil del candidato">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-6xl">
        <button type="button" onClick={() => router.push("/home/candidates")} className="mb-4 inline-flex items-center gap-2 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a candidatos</button>
        {loading ? <TableSkeleton rows={6} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={load} /> : null}
        {!loading && candidate ? (
          <>
            <ProfileHeader candidate={candidate} completeness={completeness} onEdit={() => setEditing(true)} />
            <nav className="mt-5 flex gap-1 overflow-x-auto rounded-xl border border-gray-100 bg-white p-1 shadow-sm" aria-label="Secciones del perfil">
              {([['profile', 'Perfil'], ['documents', `Documentos (${candidate.documents.length})`], ['postulations', `Postulaciones (${postulations.length})`], ['activity', 'Actividad']] as Array<[Tab, string]>).map(([key, label]) => <button key={key} type="button" onClick={() => setTab(key)} className={`whitespace-nowrap rounded-lg px-4 py-2.5 text-sm font-semibold transition ${tab === key ? "bg-[var(--ucb-purple)] text-white" : "text-gray-500 hover:bg-gray-50 hover:text-gray-800"}`}>{label}</button>)}
            </nav>
            <div className="mt-5">
              {tab === "profile" ? <ProfileTab candidate={candidate} /> : null}
              {tab === "documents" ? <DocumentsTab documents={candidate.documents} onUpload={() => setUploading(true)} /> : null}
              {tab === "postulations" ? <PostulationsTab postulations={postulations} /> : null}
              {tab === "activity" ? <ActivityTab candidate={candidate} /> : null}
            </div>
          </>
        ) : null}
      </div>

      <Modal open={editing && candidate !== null} title="Editar perfil" description="Actualiza los datos principales del candidato." onClose={() => !saving && setEditing(false)} size="lg">
        {candidate ? <EditCandidateForm candidate={candidate} saving={saving} onCancel={() => setEditing(false)} onSave={updateCandidate} /> : null}
      </Modal>
      <Modal open={uploading} title="Adjuntar documento" description="El documento quedará pendiente de verificación." onClose={() => !saving && setUploading(false)} size="md">
        <DocumentUpload saving={saving} onCancel={() => setUploading(false)} onSave={addDocument} />
      </Modal>
    </AppShell>
  );
}

function ProfileHeader({ candidate, completeness, onEdit }: { candidate: Candidate; completeness: number; onEdit: () => void }) {
  const initials = candidate.name.split(" ").slice(0, 2).map((part) => part[0]).join("");
  return <header className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div className="flex flex-col justify-between gap-5 sm:flex-row sm:items-center"><div className="flex items-center gap-4"><div className="flex h-16 w-16 items-center justify-center rounded-full bg-[var(--ucb-purple)] text-xl font-bold text-white">{initials}</div><div><h1 className="text-2xl font-bold text-gray-900">{candidate.name}</h1><p className="mt-1 text-sm text-gray-500">CI {candidate.documentNumber} · {candidate.email}</p></div></div><Button variant="secondary" onClick={onEdit}>Editar perfil</Button></div><div className="mt-6"><div className="mb-2 flex items-center justify-between text-xs"><span className="font-semibold text-gray-600">Completitud del perfil</span><span className="font-bold text-[var(--ucb-purple)]">{completeness}%</span></div><div className="h-2 overflow-hidden rounded-full bg-gray-100"><div className="h-full rounded-full bg-[var(--ucb-purple)]" style={{ width: `${completeness}%` }} /></div></div></header>;
}

function ProfileTab({ candidate }: { candidate: Candidate }) {
  return <div className="grid grid-cols-1 gap-5 lg:grid-cols-3"><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm lg:col-span-1"><h2 className="font-bold text-gray-900">Información personal</h2><dl className="mt-5 space-y-4"><Info label="Correo" value={candidate.email} /><Info label="Teléfono" value={candidate.phone} /><Info label="Dirección" value={candidate.address} /><Info label="Disponibilidad" value={availabilityLabel(candidate.availability)} /></dl><h3 className="mt-7 text-sm font-bold text-gray-900">Habilidades</h3><div className="mt-3 flex flex-wrap gap-2">{candidate.skills.map((skill) => <span key={skill} className="rounded-full bg-purple-50 px-3 py-1 text-xs font-semibold text-purple-700">{skill}</span>)}</div></section><div className="space-y-5 lg:col-span-2"><TimelineSection title="Formación" items={candidate.education.map((item) => ({ id: item.id, title: item.degree, subtitle: item.institution, meta: String(item.year) }))} /><TimelineSection title="Experiencia" items={candidate.experience.map((item) => ({ id: item.id, title: item.role, subtitle: item.organization, meta: item.period }))} /></div></div>;
}

function DocumentsTab({ documents, onUpload }: { documents: CandidateDocument[]; onUpload: () => void }) {
  return <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div className="flex items-center justify-between gap-4"><div><h2 className="font-bold text-gray-900">Documentos</h2><p className="mt-1 text-sm text-gray-500">Currículums, certificados e identificaciones vinculadas.</p></div><Button onClick={onUpload}>Adjuntar documento</Button></div>{documents.length === 0 ? <div className="mt-5"><EmptyState title="Sin documentos" description="Adjunta el primer documento del candidato." /></div> : <div className="mt-5 divide-y divide-gray-100">{documents.map((document) => <div key={document.id} className="flex flex-col justify-between gap-3 py-4 sm:flex-row sm:items-center"><div className="flex items-center gap-3"><span className="flex h-10 w-10 items-center justify-center rounded-lg bg-gray-50 text-gray-400">▤</span><div><p className="font-medium text-gray-800">{document.name}</p><p className="text-xs text-gray-400">{documentTypeLabel(document.type)} · {new Date(document.uploadDate).toLocaleDateString("es-BO")}</p></div></div><DocumentStatus status={document.status} /></div>)}</div>}</section>;
}

function PostulationsTab({ postulations }: { postulations: Postulation[] }) {
  if (postulations.length === 0) return <EmptyState title="Sin postulaciones" description="Este candidato todavía no está vinculado a una convocatoria." />;
  return <div className="space-y-3">{postulations.map((item) => <article key={item.id} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center"><div><h3 className="font-semibold text-gray-900">{item.convocatoryTitle}</h3><p className="mt-1 text-xs text-gray-400">Registrada el {new Date(item.applicationDate).toLocaleDateString("es-BO")}</p></div><span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-700">{postulationStatus(item.status)}</span></div></article>)}</div>;
}

function ActivityTab({ candidate }: { candidate: Candidate }) {
  const events = [{ title: "Perfil creado", date: candidate.createdAt, detail: "Registro inicial del candidato." }, ...candidate.documents.map((document) => ({ title: "Documento adjuntado", date: document.uploadDate, detail: document.name }))].sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime());
  return <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Historial de actividad</h2><ol className="mt-6 space-y-5">{events.map((event, index) => <li key={`${event.title}-${event.date}`} className="flex gap-4"><div className="flex flex-col items-center"><span className="h-3 w-3 rounded-full bg-[var(--ucb-purple)]" />{index < events.length - 1 ? <span className="h-full w-px bg-gray-200" /> : null}</div><div className="pb-4"><p className="text-sm font-semibold text-gray-800">{event.title}</p><p className="mt-1 text-sm text-gray-500">{event.detail}</p><p className="mt-1 text-xs text-gray-400">{new Date(event.date).toLocaleString("es-BO")}</p></div></li>)}</ol></section>;
}

function EditCandidateForm({ candidate, saving, onCancel, onSave }: { candidate: Candidate; saving: boolean; onCancel: () => void; onSave: (updates: Partial<Candidate>) => Promise<void> }) {
  const [form, setForm] = useState({ name: candidate.name, documentNumber: candidate.documentNumber, email: candidate.email, phone: candidate.phone, address: candidate.address, availability: candidate.availability, skills: candidate.skills.join(", ") });
  return <form onSubmit={(event) => { event.preventDefault(); void onSave({ ...form, skills: form.skills.split(",").map((skill) => skill.trim()).filter(Boolean) }); }} className="space-y-5"><div className="grid grid-cols-1 gap-5 md:grid-cols-2"><div className="md:col-span-2"><InputField label="Nombre completo" required value={form.name} onChange={(event) => setForm((current) => ({ ...current, name: event.target.value }))} /></div><InputField label="Documento" required value={form.documentNumber} onChange={(event) => setForm((current) => ({ ...current, documentNumber: event.target.value }))} /><InputField label="Correo" type="email" required value={form.email} onChange={(event) => setForm((current) => ({ ...current, email: event.target.value }))} /><InputField label="Teléfono" value={form.phone} onChange={(event) => setForm((current) => ({ ...current, phone: event.target.value }))} /><InputField label="Dirección" value={form.address} onChange={(event) => setForm((current) => ({ ...current, address: event.target.value }))} /><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Disponibilidad</span><select value={form.availability} onChange={(event) => setForm((current) => ({ ...current, availability: event.target.value as Candidate["availability"] }))} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm"><option value="immediate">Inmediata</option><option value="15_days">15 días</option><option value="30_days">30 días</option></select></label><div className="md:col-span-2"><InputField label="Habilidades separadas por comas" value={form.skills} onChange={(event) => setForm((current) => ({ ...current, skills: event.target.value }))} /></div></div><div className="flex justify-end gap-3 border-t border-gray-100 pt-5"><Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button><Button type="submit" loading={saving}>Guardar cambios</Button></div></form>;
}

function DocumentUpload({ saving, onCancel, onSave }: { saving: boolean; onCancel: () => void; onSave: (file: File, type: CandidateDocument["type"]) => Promise<void> }) {
  const [file, setFile] = useState<File | null>(null); const [type, setType] = useState<CandidateDocument["type"]>("cv");
  return <div><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Tipo de documento</span><select value={type} onChange={(event) => setType(event.target.value as CandidateDocument["type"])} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm"><option value="cv">Currículum</option><option value="certificate">Certificado</option><option value="identity">Identificación</option><option value="other">Otro</option></select></label><label className="mt-5 flex cursor-pointer flex-col items-center rounded-xl border-2 border-dashed border-gray-200 px-5 py-8 text-center hover:border-[var(--ucb-purple)]"><span className="text-2xl text-[var(--ucb-purple)]">⇧</span><span className="mt-2 text-sm font-semibold text-gray-700">{file?.name ?? "Seleccionar archivo"}</span><input type="file" className="hidden" onChange={(event) => setFile(event.target.files?.[0] ?? null)} /></label><div className="mt-6 flex justify-end gap-3"><Button variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button><Button disabled={!file} loading={saving} onClick={() => file && void onSave(file, type)}>Adjuntar</Button></div></div>;
}

function TimelineSection({ title, items }: { title: string; items: Array<{ id: string; title: string; subtitle: string; meta: string }> }) { return <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">{title}</h2><div className="mt-5 space-y-5">{items.map((item) => <div key={item.id} className="border-l-2 border-purple-100 pl-4"><p className="font-semibold text-gray-800">{item.title}</p><p className="mt-1 text-sm text-gray-500">{item.subtitle}</p><p className="mt-1 text-xs text-gray-400">{item.meta}</p></div>)}</div></section>; }
function Info({ label, value }: { label: string; value: string }) { return <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</dt><dd className="mt-1 text-sm text-gray-700">{value || "—"}</dd></div>; }
function DocumentStatus({ status }: { status: CandidateDocument["status"] }) { const labels = { verified: "Verificado", pending: "Pendiente", observed: "Observado" }; const styles = { verified: "bg-green-50 text-green-700", pending: "bg-amber-50 text-amber-700", observed: "bg-red-50 text-red-700" }; return <span className={`rounded-full px-3 py-1 text-xs font-semibold ${styles[status]}`}>{labels[status]}</span>; }
function documentTypeLabel(type: CandidateDocument["type"]) { return { cv: "Currículum", certificate: "Certificado", identity: "Identificación", other: "Otro" }[type]; }
function availabilityLabel(value: Candidate["availability"]) { return { immediate: "Inmediata", "15_days": "En 15 días", "30_days": "En 30 días" }[value]; }
function postulationStatus(status: Postulation["status"]) { return { pending: "Recepción", in_review: "En revisión", approved: "Aprobada", rejected: "Rechazada" }[status]; }
function normalize(value: string) { return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^a-zA-Z0-9]/g, "").toLowerCase(); }
