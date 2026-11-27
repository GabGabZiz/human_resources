"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import UploadResumeModal from "@/components/resumes/UploadResumeModal";
import { ActionMenu, Button, Column, DataTable, ErrorState, SearchBar, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { formatApiDateForDisplay } from "@/lib/dates";
import { CandidateResume, CandidateResumesResponse } from "@/types";

export default function ResumesPage() {
  return <RequireAuth><ResumesContent /></RequireAuth>;
}

function ResumesContent() {
  const router = useRouter();
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [resumes, setResumes] = useState<CandidateResume[]>([]);
  const [total, setTotal] = useState(0);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [uploadOpen, setUploadOpen] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async (signal?: AbortSignal) => {
    setLoading(true);
    setError("");
    try {
      const params = new URLSearchParams({ size: "100", sort: "txDate,desc" });
      if (search.trim()) params.set("q", search.trim());
      const response = await fetch(`/api/resumes?${params.toString()}`, { cache: "no-store", signal });
      const data = (await response.json()) as CandidateResumesResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las hojas de vida.");
      setResumes(data.resumes);
      setTotal(data.total);
    } catch (loadError) {
      if (loadError instanceof DOMException && loadError.name === "AbortError") return;
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar las hojas de vida.");
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    const controller = new AbortController();
    const timer = window.setTimeout(() => { void load(controller.signal); }, 250);
    return () => { window.clearTimeout(timer); controller.abort(); };
  }, [load]);

  const columns: Column<CandidateResume>[] = [
    {
      key: "candidateName",
      header: "Candidato",
      render: (row) => <button type="button" onClick={() => router.push(`/home/candidates/${row.candidateId}?tab=resumes`)} className="max-w-[240px] truncate text-left font-semibold text-gray-800 hover:text-[var(--ucb-purple)]">{row.candidateName}</button>,
      width: "250px",
    },
    {
      key: "version",
      header: "Versión",
      render: (row) => <span className="rounded-full bg-purple-50 px-3 py-1 text-xs font-bold text-purple-700">v{row.version}</span>,
      width: "90px",
    },
    {
      key: "fileName",
      header: "Archivo PDF",
      render: (row) => row.hasFile ? <div className="max-w-[300px]"><p className="truncate text-sm font-medium text-gray-700" title={row.fileName}>{row.fileName}</p><p className="mt-1 text-xs text-gray-400">{formatBytes(row.fileSize)}</p></div> : <span className="text-sm text-amber-600">Versión sin archivo</span>,
      width: "320px",
    },
    {
      key: "date",
      header: "Fecha",
      render: (row) => <span className="text-gray-500">{formatApiDateForDisplay(row.date)}</span>,
      width: "150px",
    },
    {
      key: "extractionStatus",
      header: "Extracción",
      render: (row) => <div><span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${row.extractionStatus === "processed" ? "bg-green-50 text-green-700" : row.extractionStatus === "partial" ? "bg-amber-50 text-amber-700" : "bg-gray-100 text-gray-600"}`}>{row.extractionStatus === "processed" ? "Procesada" : row.extractionStatus === "partial" ? "Revisar" : "Sin procesar"}</span>{row.extractedRecords > 0 ? <p className="mt-1 text-xs text-gray-400">{row.extractedRecords} registros</p> : null}</div>,
      width: "130px",
    },
    {
      key: "place",
      header: "Lugar",
      render: (row) => <span className="text-gray-500">{row.place || "—"}</span>,
      width: "150px",
    },
    {
      key: "__actions__",
      header: "",
      render: (row) => <div className="flex justify-end"><ActionMenu actions={[
        ...(row.hasFile ? [
          { label: "Ver PDF", onClick: () => window.open(`/api/resumes/${row.id}/file`, "_blank", "noopener,noreferrer") },
          { label: "Descargar PDF", onClick: () => { window.location.href = `/api/resumes/${row.id}/file?download=true`; } },
        ] : []),
        { label: "Abrir perfil", onClick: () => router.push(`/home/candidates/${row.candidateId}?tab=resumes`) },
      ]} /></div>,
      width: "60px",
    },
  ];

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Hojas de vida">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div><h1 className="text-2xl font-bold tracking-tight text-gray-900">Hojas de vida</h1><p className="mt-1 text-sm text-gray-500">{total} versiones registradas.</p></div>
        {canWrite ? <Button onClick={() => setUploadOpen(true)}>Registrar hoja de vida</Button> : null}
      </div>
      <div className="mb-5 max-w-2xl"><SearchBar value={search} onChange={setSearch} placeholder="Buscar por candidato, documento o archivo PDF..." /></div>
      {loading ? <TableSkeleton rows={7} /> : null}
      {!loading && error ? <ErrorState message={error} onRetry={() => void load()} /> : null}
      {!loading && !error ? <DataTable<CandidateResume> columns={columns} rows={resumes} keyField="id" emptyMessage="No se encontraron hojas de vida." /> : null}
      {canWrite && uploadOpen ? <UploadResumeModal open onClose={() => setUploadOpen(false)} onUploaded={async (resume, createdCandidate, manualEntry, postulation) => { setUploadOpen(false); await load(); setToast({ type: resume.extractionStatus === "partial" ? "warning" : "success", text: `${createdCandidate ? `Candidato ${resume.candidateName} creado. ` : ""}${manualEntry ? `Hoja de vida registrada manualmente con ${resume.extractedRecords} registros.` : `Hoja de vida importada: ${resume.extractedRecords} registros extraídos${resume.extractionStatus === "partial" ? ". Revisa las advertencias de extracción." : "."}`}${postulation ? ` Postulación creada en ${postulation.convocatoryTitle}.` : ""}` }); }} /> : null}
    </AppShell>
  );
}

function formatBytes(value: number | null) {
  if (value === null) return "Tamaño desconocido";
  if (value < 1024) return `${value} B`;
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
  return `${(value / 1024 / 1024).toFixed(1)} MB`;
}
