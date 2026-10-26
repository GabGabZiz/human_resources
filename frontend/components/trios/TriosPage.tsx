"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import { ActionMenu, Button, Column, DataTable, EmptyState, ErrorState, Modal, SearchBar, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { Trio, TriosResponse } from "@/types";

const STATUS_LABELS: Record<Trio["status"], string> = { draft: "Borrador", submitted: "En revisión", approved: "Aprobada", observed: "Observada", active: "Activa", inactive: "Inactiva" };
const STATUS_STYLES: Record<Trio["status"], string> = { draft: "bg-gray-100 text-gray-700", submitted: "bg-blue-50 text-blue-700", approved: "bg-green-50 text-green-700", observed: "bg-amber-50 text-amber-700", active: "bg-green-50 text-green-700", inactive: "bg-gray-100 text-gray-600" };

export default function TriosPage() { return <RequireAuth><TriosContent /></RequireAuth>; }

function TriosContent() {
  const { user } = useAuth();
  const router = useRouter();
  const [trios, setTrios] = useState<Trio[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<"all" | Trio["status"]>("all");
  const [detail, setDetail] = useState<Trio | null>(null);
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const response = await fetch("/api/trios", { cache: "no-store" });
      const data = (await response.json()) as TriosResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las ternas.");
      setTrios(data.trios);
    } catch (loadError) { setError(loadError instanceof Error ? loadError.message : "No fue posible cargar las ternas."); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { void load(); }, [load]);

  const filtered = useMemo(() => {
    const term = search.trim().toLocaleLowerCase("es");
    return trios.filter((trio) => (status === "all" || trio.status === status) && (!term || trio.name.toLocaleLowerCase("es").includes(term) || trio.convocatoryTitle?.toLocaleLowerCase("es").includes(term) || trio.members?.some((member) => member.candidateName.toLocaleLowerCase("es").includes(term))));
  }, [trios, search, status]);

  async function submitForReview(trio: Trio) {
    setSaving(true);
    try {
      const response = await fetch(`/api/trios/${trio.id}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ status: "submitted" }) });
      const data = (await response.json()) as { trio?: Trio; message?: string };
      if (!response.ok || !data.trio) throw new Error(data.message ?? "No fue posible enviar la terna.");
      setTrios((current) => current.map((item) => item.id === data.trio!.id ? data.trio! : item));
      setDetail(data.trio); setToast({ type: "success", text: "Terna enviada a revisión." });
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible actualizar la terna." }); }
    finally { setSaving(false); }
  }

  const columns: Column<Trio>[] = [
    { key: "name", header: "Terna", width: "25%", render: (row) => <button type="button" onClick={() => router.push(`/home/trios/${row.id}`)} className="text-left"><span className="block font-semibold text-gray-900 hover:text-[var(--ucb-purple)]">{row.name}</span><span className="mt-1 block text-xs text-gray-400">{row.createdAt ? new Date(row.createdAt).toLocaleDateString("es-BO") : "—"}</span></button> },
    { key: "convocatoryTitle", header: "Convocatoria", width: "28%", render: (row) => <span className="line-clamp-2 text-gray-500">{row.convocatoryTitle ?? "Sin convocatoria"}</span> },
    { key: "members", header: "Integrantes", width: "25%", render: (row) => <div className="space-y-1 text-xs text-gray-600">{(row.members ?? []).map((member) => <p key={member.evaluationId} className="truncate">{member.candidateName}</p>)}</div> },
    { key: "status", header: "Estado", width: "120px", render: (row) => <StatusBadge status={row.status} /> },
    { key: "__actions__", header: "", width: "60px", render: (row) => <div className="flex justify-end"><ActionMenu actions={[{ label: "Abrir revisión", onClick: () => router.push(`/home/trios/${row.id}`) }, ...(row.status === "draft" && (row.members?.length ?? 0) === 3 ? [{ label: "Enviar a revisión", onClick: () => void submitForReview(row) }] : [])]} /></div> },
  ];

  if (!user) return null;
  return <AppShell user={user} pageTitle="Gestión de ternas"><Toast message={toast} onClose={() => setToast(null)} /><div className="mx-auto max-w-7xl"><div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-end"><div><h1 className="text-2xl font-bold text-gray-900">Ternas</h1><p className="mt-1 text-sm text-gray-500">Administra las selecciones de tres candidatos por convocatoria.</p></div><Button onClick={() => router.push("/home/trios/create")}>+ Crear terna</Button></div><section className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm"><div className="grid grid-cols-1 gap-3 md:grid-cols-[1fr_200px_auto]"><SearchBar value={search} onChange={setSearch} placeholder="Buscar terna, convocatoria o integrante..." /><select value={status} onChange={(event) => setStatus(event.target.value as typeof status)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"><option value="all">Todos los estados</option><option value="draft">Borrador</option><option value="submitted">En revisión</option><option value="approved">Aprobada</option><option value="observed">Observada</option></select><Button variant="ghost" onClick={() => { setSearch(""); setStatus("all"); }}>Limpiar</Button></div></section>{loading ? <TableSkeleton rows={5} /> : null}{!loading && error ? <ErrorState message={error} onRetry={load} /> : null}{!loading && !error && trios.length === 0 ? <EmptyState title="Todavía no hay ternas" description="Crea una terna seleccionando tres candidatos elegibles." action={<Button onClick={() => router.push("/home/trios/create")}>Crear terna</Button>} /> : null}{!loading && !error && trios.length > 0 ? <DataTable columns={columns} rows={filtered} keyField="id" emptyMessage="No se encontraron ternas." /> : null}</div><Modal open={detail !== null} title="Detalle de terna" onClose={() => !saving && setDetail(null)} size="lg">{detail ? <TrioDetail trio={detail} saving={saving} onSubmit={() => void submitForReview(detail)} /> : null}</Modal></AppShell>;
}

function TrioDetail({ trio, saving, onSubmit }: { trio: Trio; saving: boolean; onSubmit: () => void }) {
  return <div className="space-y-6"><div className="flex flex-wrap items-center gap-3"><StatusBadge status={trio.status} /><span className="text-sm text-gray-500">{trio.convocatoryTitle}</span></div><div><h3 className="text-xl font-bold text-gray-900">{trio.name}</h3><p className="mt-2 text-sm leading-6 text-gray-600">{trio.justification || "Sin justificación registrada."}</p></div><div><h4 className="text-sm font-bold text-gray-900">Integrantes</h4><div className="mt-3 space-y-3">{(trio.members ?? []).map((member) => <article key={member.evaluationId} className="flex items-center justify-between rounded-xl border border-gray-100 p-4"><div><p className="font-semibold text-gray-800">{member.candidateName}</p><p className="mt-1 text-xs text-gray-400">Postulación {member.postulationId}</p></div><div className="text-right"><p className="text-sm font-bold text-[var(--ucb-purple)]">{member.totalScore.toFixed(1)} pts</p><p className="mt-1 text-xs text-gray-400">Puesto {member.rank ?? "—"}</p></div></article>)}</div></div><dl className="grid grid-cols-1 gap-4 rounded-xl bg-gray-50 p-4 sm:grid-cols-2"><div><dt className="text-xs font-semibold uppercase text-gray-400">Creada por</dt><dd className="mt-1 text-sm text-gray-700">{trio.createdBy ?? "—"}</dd></div><div><dt className="text-xs font-semibold uppercase text-gray-400">Fecha</dt><dd className="mt-1 text-sm text-gray-700">{trio.createdAt ? new Date(trio.createdAt).toLocaleString("es-BO") : "—"}</dd></div></dl>{trio.status === "draft" && (trio.members?.length ?? 0) === 3 ? <div className="flex justify-end"><Button loading={saving} onClick={onSubmit}>Enviar a revisión</Button></div> : null}</div>;
}
function StatusBadge({ status }: { status: Trio["status"] }) { return <span className={`rounded-full px-3 py-1 text-xs font-semibold ${STATUS_STYLES[status]}`}>{STATUS_LABELS[status]}</span>; }
