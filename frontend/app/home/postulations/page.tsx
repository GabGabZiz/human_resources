"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import { ActionMenu, Button, Column, ConfirmDialog, DataTable, EmptyState, ErrorState, SearchBar, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { formatApiDateForDisplay } from "@/lib/dates";
import {
  POSTULATION_STATE_LABELS as STATE_LABELS,
  POSTULATION_STATE_OPTIONS,
} from "@/lib/postulation-states";
import {
  ConvocatoriesResponse,
  Convocatory,
  Postulation,
  PostulationsResponse,
  PostulationState,
} from "@/types";

export default function PostulationsPage() {
  return <RequireAuth><PostulationsContent /></RequireAuth>;
}

function PostulationsContent() {
  const router = useRouter();
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [postulations, setPostulations] = useState<Postulation[]>([]);
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [state, setState] = useState<PostulationState | "">("");
  const [callId, setCallId] = useState("");
  const [deleteTarget, setDeleteTarget] = useState<Postulation | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async (signal?: AbortSignal) => {
    if (!callId) {
      setPostulations([]);
      setTotal(0);
      setError("");
      setLoading(false);
      return;
    }

    setLoading(true);
    setError("");
    try {
      const params = new URLSearchParams({ size: "100", sort: "registerDate,desc" });
      if (search.trim()) params.set("q", search.trim());
      if (state) params.set("state", state);
      params.set("callId", callId);
      const response = await fetch(`/api/postulations?${params.toString()}`, { cache: "no-store", signal });
      const data = (await response.json()) as PostulationsResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las postulaciones.");
      setPostulations(data.postulations);
      setTotal(data.total);
    } catch (loadError) {
      if (loadError instanceof DOMException && loadError.name === "AbortError") return;
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar las postulaciones.");
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, [callId, search, state]);

  const loadConvocatories = useCallback(async (signal?: AbortSignal) => {
    try {
      const response = await fetch("/api/convocatories?size=100&sort=publicationDate,desc", {
        cache: "no-store",
        signal,
      });
      const data = (await response.json()) as ConvocatoriesResponse & { message?: string };
      if (!response.ok) {
        throw new Error(data.message ?? "No fue posible cargar las convocatorias.");
      }
      setConvocatories(data.convocatories);
    } catch (loadError) {
      if (loadError instanceof DOMException && loadError.name === "AbortError") return;
      setToast({
        type: "error",
        text: loadError instanceof Error
          ? loadError.message
          : "No fue posible cargar las convocatorias.",
      });
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    if (!callId) {
      setPostulations([]);
      setTotal(0);
      setError("");
      setLoading(false);
      return () => controller.abort();
    }

    setLoading(true);
    const timer = window.setTimeout(() => { void load(controller.signal); }, 250);
    return () => { window.clearTimeout(timer); controller.abort(); };
  }, [callId, load]);

  useEffect(() => {
    const controller = new AbortController();
    void loadConvocatories(controller.signal);
    return () => controller.abort();
  }, [loadConvocatories]);

  async function deletePostulation() {
    if (!deleteTarget) return;

    setDeleting(true);
    try {
      const response = await fetch(`/api/postulations/${deleteTarget.id}`, { method: "DELETE" });
      const data = response.status === 204
        ? null
        : (await response.json()) as { message?: string };
      if (!response.ok) {
        throw new Error(data?.message ?? "No fue posible eliminar la postulación.");
      }

      setPostulations((current) => current.filter((item) => item.id !== deleteTarget.id));
      setTotal((current) => Math.max(0, current - 1));
      setDeleteTarget(null);
      setToast({ type: "success", text: "Postulación eliminada correctamente." });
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

  const columns: Column<Postulation>[] = [
    {
      key: "candidateName",
      header: "Candidato",
      render: (row) => <span className="block max-w-[220px] truncate font-medium text-gray-800" title={row.candidateName}>{row.candidateName}</span>,
      width: "230px",
    },
    {
      key: "convocatoryTitle",
      header: "Convocatoria",
      render: (row) => <span className="block max-w-[280px] truncate text-gray-500" title={row.convocatoryTitle}>{row.convocatoryTitle}</span>,
      width: "300px",
    },
    {
      key: "applicationDate",
      header: "Recepción",
      render: (row) => <span className="text-gray-500">{formatApiDateForDisplay(row.applicationDate)}</span>,
      width: "140px",
    },
    {
      key: "state",
      header: "Estado",
      render: (row) => <StateBadge state={row.state} />,
      width: "150px",
    },
    {
      key: "__actions__",
      header: "",
      render: (row) => <div className="flex justify-end"><ActionMenu actions={[
        { label: "Ver detalles", onClick: () => router.push(`/home/postulations/${row.id}`) },
        { label: "Ver candidato", onClick: () => router.push(`/home/candidates/${row.candidateId}`) },
        ...(canWrite ? [
          { label: "Cambiar estado", onClick: () => router.push(`/home/postulations/${row.id}?action=stage`) },
          { label: "Eliminar postulación", onClick: () => setDeleteTarget(row), danger: true },
        ] : []),
      ]} /></div>,
      width: "60px",
    },
  ];

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Postulaciones">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">Postulaciones</h1>
          <p className="mt-1 text-sm text-gray-500">
            {callId
              ? `${total} ${total === 1 ? "postulación encontrada" : "postulaciones encontradas"} en la convocatoria.`
              : "Selecciona una convocatoria para consultar sus postulaciones."}
          </p>
        </div>
        {canWrite ? <Button onClick={() => router.push("/home/postulations/intake")}><span aria-hidden="true" className="text-lg leading-none">+</span>Nueva postulación</Button> : null}
      </div>

      <div className="mb-5 flex flex-col gap-3 lg:flex-row">
        <select
          aria-label="Filtrar por convocatoria"
          value={callId}
          onChange={(event) => {
            setCallId(event.target.value);
            setSearch("");
            setState("");
            setPostulations([]);
            setTotal(0);
            setError("");
          }}
          className="min-w-64 rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"
        >
          <option value="">Selecciona una convocatoria</option>
          {convocatories.map((convocatory) => (
            <option key={convocatory.id} value={convocatory.id}>
              {convocatory.title}
            </option>
          ))}
        </select>
        {callId ? (
          <>
            <SearchBar value={search} onChange={setSearch} placeholder="Buscar por candidato..." />
            <select aria-label="Filtrar por estado" value={state} onChange={(event) => setState(event.target.value as PostulationState | "")} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600">
              <option value="">Todos los estados</option>
              {POSTULATION_STATE_OPTIONS.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
            </select>
            <Button
              variant="ghost"
              onClick={() => {
                setCallId("");
                setSearch("");
                setState("");
              }}
            >
              Limpiar
            </Button>
          </>
        ) : null}
      </div>

      {!callId ? (
        <EmptyState
          title="Selecciona una convocatoria"
          description="Las postulaciones se cargarán únicamente para la convocatoria que elijas en el filtro superior."
        />
      ) : null}
      {callId && loading ? <TableSkeleton rows={7} /> : null}
      {callId && !loading && error ? <ErrorState message={error} onRetry={() => void load()} /> : null}
      {callId && !loading && !error ? <DataTable<Postulation> columns={columns} rows={postulations} keyField="id" emptyMessage="No hay postulaciones que coincidan con los filtros de esta convocatoria." /> : null}
      {canWrite ? <ConfirmDialog
        open={deleteTarget !== null}
        title="Eliminar postulación"
        message={deleteTarget
          ? `Se eliminará la postulación de ${deleteTarget.candidateName} en “${deleteTarget.convocatoryTitle}”. Esta acción no se puede deshacer.`
          : ""}
        confirmLabel="Eliminar"
        danger
        loading={deleting}
        onConfirm={() => void deletePostulation()}
        onClose={() => { if (!deleting) setDeleteTarget(null); }}
      /> : null}
    </AppShell>
  );
}

function StateBadge({ state }: { state: PostulationState }) {
  const style = state === "approved" ? "bg-green-50 text-green-700" : state === "rejected" || state === "closed" ? "bg-red-50 text-red-700" : state === "observed" ? "bg-amber-50 text-amber-700" : state === "received" ? "bg-yellow-50 text-yellow-700" : "bg-purple-50 text-purple-700";
  return <span className={`rounded-full px-3 py-1 text-xs font-medium ${style}`}>{STATE_LABELS[state]}</span>;
}
