"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { AppShell } from "@/components/layout";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import ConvocatoryForm from "./ConvocatoryForm";
import {
  ActionMenu,
  Button,
  Column,
  ConfirmDialog,
  DataTable,
  EmptyState,
  ErrorState,
  Modal,
  Pagination,
  SearchBar,
  TableSkeleton,
  Toast,
  ToastMessage,
} from "@/components/ui";
import {
  Convocatory,
  ConvocatoryPayload,
  ConvocatoriesResponse,
  ConvocatoryStatus,
} from "@/types";

const PAGE_SIZE = 6;
const STATUS_LABELS: Record<ConvocatoryStatus, string> = {
  draft: "Borrador",
  open: "Abierta",
  closed: "Cerrada",
};
const STATUS_STYLES: Record<ConvocatoryStatus, string> = {
  draft: "border-gray-200 bg-gray-50 text-gray-700",
  open: "border-green-200 bg-green-50 text-green-700",
  closed: "border-red-200 bg-red-50 text-red-700",
};

type Confirmation =
  | { action: "close" | "delete"; convocatory: Convocatory }
  | null;

async function parseResponse<T>(response: Response): Promise<T> {
  const data = (await response.json()) as T & { message?: string };
  if (!response.ok) throw new Error(data.message ?? "La operación no pudo completarse.");
  return data;
}

export default function ConvocatoriesPage() {
  return (
    <RequireAuth>
      <ConvocatoriesContent />
    </RequireAuth>
  );
}

function ConvocatoriesContent() {
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<ConvocatoryStatus | "all">("all");
  const [unitFilter, setUnitFilter] = useState("all");
  const [page, setPage] = useState(1);
  const [editor, setEditor] = useState<Convocatory | "new" | null>(null);
  const [detail, setDetail] = useState<Convocatory | null>(null);
  const [confirmation, setConfirmation] = useState<Confirmation>(null);
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const loadConvocatories = useCallback(async () => {
    setLoading(true);
    setLoadError("");
    try {
      const response = await fetch("/api/convocatories", { cache: "no-store" });
      const data = await parseResponse<ConvocatoriesResponse>(response);
      setConvocatories(data.convocatories);
    } catch (error) {
      setLoadError(error instanceof Error ? error.message : "Revisa tu conexión e intenta nuevamente.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadConvocatories();
  }, [loadConvocatories]);

  const units = useMemo(
    () => Array.from(new Set(convocatories.map((item) => item.unit))).sort(),
    [convocatories],
  );
  const filtered = useMemo(() => {
    const term = search.trim().toLocaleLowerCase("es");
    return convocatories.filter((item) => {
      const matchesSearch =
        !term ||
        item.title.toLocaleLowerCase("es").includes(term) ||
        item.description.toLocaleLowerCase("es").includes(term) ||
        item.requirements.toLocaleLowerCase("es").includes(term) ||
        item.unit.toLocaleLowerCase("es").includes(term) ||
        item.callCode.toLocaleLowerCase("es").includes(term) ||
        item.subjectCode.toLocaleLowerCase("es").includes(term) ||
        item.subjectName.toLocaleLowerCase("es").includes(term);
      return (
        matchesSearch &&
        (statusFilter === "all" || item.status === statusFilter) &&
        (unitFilter === "all" || item.unit === unitFilter)
      );
    });
  }, [convocatories, search, statusFilter, unitFilter]);
  const visibleRows = useMemo(
    () => filtered.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE),
    [filtered, page],
  );

  function resetFilters() {
    setSearch("");
    setStatusFilter("all");
    setUnitFilter("all");
    setPage(1);
  }

  async function saveConvocatory(payload: ConvocatoryPayload) {
    setSaving(true);
    try {
      if (editor === "new") {
        const response = await fetch("/api/convocatories", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        });
        const data = await parseResponse<{ convocatory: Convocatory }>(response);
        setConvocatories((current) => [data.convocatory, ...current]);
        setToast({ type: "success", text: "Convocatoria creada correctamente." });
      } else if (editor) {
        const response = await fetch(`/api/convocatories/${editor.id}`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        });
        const data = await parseResponse<{ convocatory: Convocatory }>(response);
        setConvocatories((current) => current.map((item) => item.id === data.convocatory.id ? data.convocatory : item));
        setToast({ type: "success", text: "Cambios guardados correctamente." });
      }
      setEditor(null);
    } catch (error) {
      setToast({ type: "error", text: error instanceof Error ? error.message : "No fue posible guardar la convocatoria." });
    } finally {
      setSaving(false);
    }
  }

  async function runConfirmedAction() {
    if (!confirmation) return;
    setSaving(true);
    try {
      if (confirmation.action === "close") {
        const response = await fetch(`/api/convocatories/${confirmation.convocatory.id}`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ status: "closed" }),
        });
        const data = await parseResponse<{ convocatory: Convocatory }>(response);
        setConvocatories((current) => current.map((item) => item.id === data.convocatory.id ? data.convocatory : item));
        setToast({ type: "success", text: "La convocatoria fue cerrada." });
      } else {
        const response = await fetch(`/api/convocatories/${confirmation.convocatory.id}`, { method: "DELETE" });
        await parseResponse<{ success: boolean }>(response);
        setConvocatories((current) => current.filter((item) => item.id !== confirmation.convocatory.id));
        setToast({ type: "success", text: "Convocatoria eliminada." });
      }
      setConfirmation(null);
    } catch (error) {
      setToast({ type: "error", text: error instanceof Error ? error.message : "La operación no pudo completarse." });
    } finally {
      setSaving(false);
    }
  }

  const columns: Column<Convocatory>[] = [
    {
      key: "title",
      header: "Convocatoria",
      width: "28%",
      render: (row) => (
        <button type="button" onClick={() => setDetail(row)} className="max-w-[260px] text-left font-semibold text-gray-900 hover:text-[var(--ucb-purple)]">
          <span className="block truncate" title={row.title}>{row.title}</span>
          <span className="mt-1 block text-xs font-normal text-gray-400">{row.callCode} · {row.subjectCode || "Sin código"} · {row.unit}</span>
        </button>
      ),
    },
    {
      key: "description",
      header: "Descripción",
      width: "32%",
      render: (row) => <span className="line-clamp-2 text-gray-500" title={row.description}>{row.description}</span>,
    },
    {
      key: "deadline",
      header: "Fecha límite",
      width: "140px",
      render: (row) => <span>{new Date(`${row.deadline}T12:00:00`).toLocaleDateString("es-BO")}</span>,
    },
    {
      key: "status",
      header: "Estado",
      width: "120px",
      render: (row) => <StatusBadge status={row.status} />,
    },
    {
      key: "__actions__",
      header: "Acciones",
      width: "90px",
      render: (row) => (
        <div className="flex justify-end">
          <ActionMenu actions={[
            { label: "Ver detalle", onClick: () => setDetail(row) },
            ...(canWrite ? [
              { label: "Editar", onClick: () => setEditor(row) },
              ...(row.status !== "closed" ? [{ label: "Cerrar convocatoria", onClick: () => setConfirmation({ action: "close", convocatory: row }) }] : []),
              { label: "Eliminar", onClick: () => setConfirmation({ action: "delete", convocatory: row }), danger: true },
            ] : []),
          ]} />
        </div>
      ),
    },
  ];

  if (!user) return null;

  return (
    <AppShell user={user} pageTitle="Gestión de convocatorias">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">Convocatorias</h1>
          <p className="mt-1 text-sm text-gray-500">Crea, publica y administra los procesos de selección.</p>
        </div>
        {canWrite ? <Button onClick={() => setEditor("new")}><span aria-hidden="true" className="text-lg leading-none">+</span>Nueva convocatoria</Button> : null}
      </div>

      <div className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-[1fr_180px_220px_auto]">
          <SearchBar value={search} onChange={(value) => { setSearch(value); setPage(1); }} placeholder="Buscar por título, unidad o requisito..." />
          <select aria-label="Filtrar por estado" value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as ConvocatoryStatus | "all"); setPage(1); }} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20">
            <option value="all">Todos los estados</option><option value="draft">Borrador</option><option value="open">Abierta</option><option value="closed">Cerrada</option>
          </select>
          <select aria-label="Filtrar por unidad" value={unitFilter} onChange={(event) => { setUnitFilter(event.target.value); setPage(1); }} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20">
            <option value="all">Todas las unidades</option>
            {units.map((unit) => <option key={unit} value={unit}>{unit}</option>)}
          </select>
          <Button variant="ghost" onClick={resetFilters}>Limpiar</Button>
        </div>
        <p className="mt-3 text-xs text-gray-400">{filtered.length} resultado{filtered.length === 1 ? "" : "s"}</p>
      </div>

      {loading ? <TableSkeleton /> : null}
      {!loading && loadError ? <ErrorState message={loadError} onRetry={loadConvocatories} /> : null}
      {!loading && !loadError && convocatories.length === 0 ? (
        <EmptyState title="Todavía no hay convocatorias" description="No existen convocatorias registradas." action={canWrite ? <Button onClick={() => setEditor("new")}>Nueva convocatoria</Button> : undefined} />
      ) : null}
      {!loading && !loadError && convocatories.length > 0 ? (
        <><DataTable columns={columns} rows={visibleRows} keyField="id" emptyMessage="No hay convocatorias que coincidan con los filtros." /><Pagination page={page} pageSize={PAGE_SIZE} total={filtered.length} onPageChange={setPage} /></>
      ) : null}

      {canWrite ? <Modal open={editor !== null} title={editor === "new" ? "Nueva convocatoria" : "Editar convocatoria"} description="Completa la información principal del proceso de selección." onClose={() => !saving && setEditor(null)} size="lg">
        {editor ? <ConvocatoryForm key={editor === "new" ? "new" : editor.id} initial={editor === "new" ? undefined : editor} onSubmit={saveConvocatory} onCancel={() => setEditor(null)} saving={saving} /> : null}
      </Modal> : null}
      <Modal open={detail !== null} title="Detalle de convocatoria" onClose={() => setDetail(null)} size="lg">
        {detail ? <ConvocatoryDetail convocatory={detail} /> : null}
      </Modal>
      {canWrite ? <ConfirmDialog open={confirmation !== null} title={confirmation?.action === "delete" ? "Eliminar convocatoria" : "Cerrar convocatoria"} message={confirmation?.action === "delete" ? `Se eliminará “${confirmation.convocatory.title}”. Esta acción no se puede deshacer.` : `Se cerrará “${confirmation?.convocatory.title}” y dejará de aceptar nuevas postulaciones.`} confirmLabel={confirmation?.action === "delete" ? "Eliminar" : "Cerrar convocatoria"} danger={confirmation?.action === "delete"} loading={saving} onClose={() => !saving && setConfirmation(null)} onConfirm={runConfirmedAction} /> : null}
    </AppShell>
  );
}

function StatusBadge({ status }: { status: ConvocatoryStatus }) {
  return <span className={`inline-flex rounded-full border px-3 py-1 text-xs font-semibold ${STATUS_STYLES[status]}`}>{STATUS_LABELS[status]}</span>;
}

function ConvocatoryDetail({ convocatory }: { convocatory: Convocatory }) {
  const undergraduate = convocatory.academicRequirements.filter((item) => item.type === "undergraduate");
  const postgraduate = convocatory.academicRequirements.filter((item) => item.type === "postgraduate");
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-3"><StatusBadge status={convocatory.status} /><span className="text-sm font-medium text-gray-700">{convocatory.callCode}</span><span className="text-sm text-gray-500">{convocatory.unit}</span></div>
      <div><h3 className="text-xl font-bold text-gray-900">{convocatory.title}</h3><p className="mt-2 text-sm leading-6 text-gray-600">{convocatory.description}</p></div>
      <dl className="grid grid-cols-1 gap-4 rounded-xl bg-gray-50 p-4 sm:grid-cols-2">
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">Asignatura</dt><dd className="mt-1 text-sm font-medium text-gray-800">{convocatory.subjectCode ? `${convocatory.subjectCode} · ` : ""}{convocatory.subjectName}</dd></div>
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">Experiencia mínima</dt><dd className="mt-1 text-sm font-medium text-gray-800">Profesional: {formatExperienceYears(convocatory.minimumProfessionalExperienceMonths)} · Docente: {formatExperienceYears(convocatory.minimumTeachingExperienceMonths)}</dd></div>
      </dl>
      <div className="grid gap-4 sm:grid-cols-2">
        <RequirementList title="Pregrado indispensable" items={undergraduate.map((item) => item.description)} />
        <RequirementList title="Postgrado deseable" items={postgraduate.map((item) => item.description)} />
      </div>
      <div><h4 className="text-sm font-semibold text-gray-900">Documentos de habilitación</h4><ul className="mt-2 space-y-1 text-sm text-gray-600">{convocatory.documentRequirements.map((item) => <li key={item.code}>• {item.label}{item.formatVersion ? ` (${item.formatVersion})` : ""} — {item.required ? "obligatorio" : "opcional"}</li>)}</ul></div>
      <div><h4 className="text-sm font-semibold text-gray-900">Observaciones y otros requisitos</h4><p className="mt-2 whitespace-pre-line text-sm leading-6 text-gray-600">{convocatory.requirements}</p></div>
      <dl className="grid grid-cols-1 gap-4 rounded-xl bg-gray-50 p-4 sm:grid-cols-2">
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">Fecha límite</dt><dd className="mt-1 text-sm font-medium text-gray-800">{new Date(`${convocatory.deadline}T12:00:00`).toLocaleDateString("es-BO")}</dd></div>
        <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">Publicación</dt><dd className="mt-1 text-sm font-medium text-gray-800">{new Date(`${convocatory.publicationDate}T12:00:00`).toLocaleDateString("es-BO")}</dd></div>
      </dl>
    </div>
  );
}

function RequirementList({ title, items }: { title: string; items: string[] }) {
  return <div><h4 className="text-sm font-semibold text-gray-900">{title}</h4>{items.length > 0 ? <ul className="mt-2 space-y-1 text-sm text-gray-600">{items.map((item) => <li key={item}>• {item}</li>)}</ul> : <p className="mt-2 text-sm text-gray-400">Sin alternativas registradas.</p>}</div>;
}

function formatExperienceYears(months: number): string {
  const years = months / 12;
  const formatted = new Intl.NumberFormat("es-BO", { maximumFractionDigits: 1 }).format(years);
  return `${formatted} ${years === 1 ? "año" : "años"}`;
}
