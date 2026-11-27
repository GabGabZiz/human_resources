"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import CandidateForm, {
  EMPTY_CANDIDATE_PAYLOAD,
} from "@/components/candidates/CandidateForm";
import UploadResumeModal from "@/components/resumes/UploadResumeModal";
import {
  SearchBar,
  Button,
  ActionMenu,
  ConfirmDialog,
  DataTable,
  Column,
  Modal,
  Pagination,
  Toast,
  ToastMessage,
} from "@/components/ui";
import {
  Candidate,
  CandidateResume,
  CandidatesResponse,
  CandidateUpdatePayload,
} from "@/types";

const PAGE_SIZE = 10;

// ─── Main Page ─────────────────────────────────────────────────────────────────
export default function CandidatosPage() {
  const router = useRouter();
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [search, setSearch] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [documentType, setDocumentType] = useState("");
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const [refreshToken, setRefreshToken] = useState(0);
  const [showUpload, setShowUpload] = useState(false);
  const [showCreate, setShowCreate] = useState(false);
  const [creating, setCreating] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Candidate | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedSearch(search.trim());
      setPage(0);
    }, 300);
    return () => window.clearTimeout(timer);
  }, [search]);

  // Fetch a single candidate page through the Next.js API bridge.
  useEffect(() => {
    const controller = new AbortController();

    async function load() {
      setLoading(true);
      setLoadError("");
      try {
        const params = new URLSearchParams({
          page: String(page),
          size: String(PAGE_SIZE),
          sort: "id,asc",
        });
        if (debouncedSearch) params.set("q", debouncedSearch);
        if (documentType) params.set("documentType", documentType);

        const res = await fetch(`/api/candidates?${params.toString()}`, {
          cache: "no-store",
          signal: controller.signal,
        });
        const data = (await res.json()) as CandidatesResponse & {
          message?: string;
        };
        if (!res.ok) {
          throw new Error(
            data.message ?? "No fue posible cargar los candidatos.",
          );
        }
        setCandidates(data.candidates);
        setTotal(data.total);
      } catch (error) {
        if (error instanceof DOMException && error.name === "AbortError")
          return;
        setLoadError(
          error instanceof Error
            ? error.message
            : "No fue posible cargar los candidatos.",
        );
      } finally {
        if (!controller.signal.aborted) setLoading(false);
      }
    }
    void load();
    return () => controller.abort();
  }, [debouncedSearch, documentType, page, refreshToken]);

  async function deleteCandidate() {
    if (!deleteTarget) return;

    setDeleting(true);
    try {
      const response = await fetch(`/api/candidates/${deleteTarget.id}`, {
        method: "DELETE",
      });
      const data =
        response.status === 204
          ? null
          : ((await response.json()) as { message?: string });

      if (!response.ok) {
        throw new Error(
          data?.message ?? "No fue posible eliminar el candidato.",
        );
      }

      setCandidates((current) =>
        current.filter((candidate) => candidate.id !== deleteTarget.id),
      );
      setTotal((current) => Math.max(0, current - 1));
      if (candidates.length === 1 && page > 0)
        setPage((current) => current - 1);
      setRefreshToken((current) => current + 1);
      setDeleteTarget(null);
      setToast({
        type: "success",
        text: "Candidato eliminado correctamente.",
      });
    } catch (error) {
      setToast({
        type: "error",
        text:
          error instanceof Error
            ? error.message
            : "No fue posible eliminar el candidato.",
      });
    } finally {
      setDeleting(false);
    }
  }

  async function createCandidate(payload: CandidateUpdatePayload) {
    setCreating(true);
    try {
      const response = await fetch("/api/candidates", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const data = (await response.json()) as {
        candidate?: Candidate;
        message?: string;
      };

      if (!response.ok || !data.candidate) {
        throw new Error(data.message ?? "No fue posible crear el candidato.");
      }

      setShowCreate(false);
      router.push(
        `/home/candidates/${encodeURIComponent(data.candidate.id)}?created=true`,
      );
    } catch (error) {
      setToast({
        type: "error",
        text:
          error instanceof Error
            ? error.message
            : "No fue posible crear el candidato.",
      });
    } finally {
      setCreating(false);
    }
  }

  // Column definitions — each is a "lens" that extracts one field from a Candidate row
  const columns: Column<Candidate>[] = [
    {
      key: "name",
      header: "Nombres",
      render: (row) => (
        <span
          className="font-medium text-gray-800 truncate max-w-[200px] block"
          title={row.name}
        >
          {row.name}
        </span>
      ),
      width: "200px",
    },
    { key: "documentNumber", header: "Nro. de Documento" },
    { key: "address", header: "Dirección" },
    { key: "phone", header: "Telefono" },
    {
      key: "email",
      header: "Correo Electrónico",
      render: (row) => (
        <span
          className="text-gray-500 truncate max-w-[160px] block"
          title={row.email}
        >
          {row.email}
        </span>
      ),
    },
    {
      key: "__actions__",
      header: "",
      render: (row) => (
        <div className="flex justify-end">
          <ActionMenu
            actions={[
              {
                label: "Ver perfil",
                onClick: () => router.push(`/home/candidates/${row.id}`),
              },
              ...(canWrite
                ? [
                    {
                      label: "Editar",
                      onClick: () =>
                        router.push(`/home/candidates/${row.id}?edit=true`),
                    },
                    {
                      label: "Eliminar",
                      onClick: () => setDeleteTarget(row),
                      danger: true,
                    },
                  ]
                : []),
            ]}
          />
        </div>
      ),
      width: "60px",
    },
  ];

  if (!user) return null;

  return (
    <AppShell user={user}>
      <Toast message={toast} onClose={() => setToast(null)} />
      {/* Page header */}
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900 tracking-tight">
          Candidatos
        </h1>
        {canWrite ? (
          <div className="flex flex-wrap gap-3">
            <Button
              variant="secondary"
              onClick={() => router.push("/home/candidates/duplicates")}
            >
              Revisar duplicados
            </Button>
            <Button variant="secondary" onClick={() => setShowUpload(true)}>
              <svg
                className="w-4 h-4"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={2}
                  d="M12 4v16m8-8H4"
                />
              </svg>
              Registrar hoja de vida
            </Button>
            <Button onClick={() => setShowCreate(true)}>Nuevo candidato</Button>
          </div>
        ) : null}
      </div>

      {/* Search + filter bar */}
      <div className="flex gap-3 mb-5">
        <SearchBar
          value={search}
          onChange={setSearch}
          placeholder="Buscar por nombre, correo o documento..."
        />
        <select
          aria-label="Filtrar por tipo de documento"
          value={documentType}
          onChange={(event) => {
            setDocumentType(event.target.value);
            setPage(0);
          }}
          className="rounded-lg border border-gray-200 bg-white px-4 py-2.5 text-sm text-gray-600 focus:border-[var(--ucb-purple)] focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/20"
        >
          <option value="">Todos los documentos</option>
          <option value="CI">Cédula de identidad</option>
          <option value="PASAPORTE">Pasaporte</option>
          <option value="DNI">DNI</option>
        </select>
      </div>

      {/* Table */}
      {loading ? (
        <div className="flex items-center justify-center py-20 text-gray-400 text-sm">
          Cargando candidatos...
        </div>
      ) : loadError ? (
        <div
          role="alert"
          className="rounded-xl border border-red-200 bg-red-50 px-5 py-4 text-sm text-red-700"
        >
          {loadError}
        </div>
      ) : (
        <>
          <DataTable<Candidate>
            columns={columns}
            rows={candidates}
            keyField="id"
            rowOffset={page * PAGE_SIZE}
            emptyMessage="No se encontraron candidatos."
          />
          <Pagination
            page={page + 1}
            pageSize={PAGE_SIZE}
            total={total}
            onPageChange={(nextPage) => setPage(nextPage - 1)}
          />
        </>
      )}

      {canWrite && showUpload ? (
        <UploadResumeModal
          open
          defaultMode="new"
          onClose={() => setShowUpload(false)}
          onUploaded={async (
            resume: CandidateResume,
            createdCandidate: boolean,
            _manualEntry: boolean,
            postulation,
          ) => {
            setShowUpload(false);
            const query = new URLSearchParams({
              tab: "resumes",
              resumeImported: "true",
            });
            if (createdCandidate) query.set("created", "true");
            if (postulation) query.set("postulationCreated", "true");
            router.push(
              `/home/candidates/${encodeURIComponent(resume.candidateId)}?${query.toString()}`,
            );
          }}
        />
      ) : null}
      {canWrite ? (
        <Modal
          open={showCreate}
          title="Nuevo candidato"
          description="Registra los datos personales del candidato. Los campos marcados son obligatorios."
          onClose={() => {
            if (!creating) setShowCreate(false);
          }}
          size="2xl"
        >
          <CandidateForm
            initialValue={EMPTY_CANDIDATE_PAYLOAD}
            saving={creating}
            submitLabel="Crear candidato"
            onCancel={() => setShowCreate(false)}
            onSubmit={createCandidate}
          />
        </Modal>
      ) : null}
      {canWrite ? (
        <ConfirmDialog
          open={deleteTarget !== null}
          title="Eliminar candidato"
          message={
            deleteTarget
              ? `¿Estás seguro de eliminar a ${deleteTarget.name}? Esta acción no se puede deshacer.`
              : ""
          }
          confirmLabel="Eliminar"
          danger
          loading={deleting}
          onConfirm={() => void deleteCandidate()}
          onClose={() => {
            if (!deleting) setDeleteTarget(null);
          }}
        />
      ) : null}
    </AppShell>
  );
}
