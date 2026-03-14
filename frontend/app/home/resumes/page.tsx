"use client";

import { useEffect, useState, useMemo } from "react";
import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import {
  SearchBar,
  FilterButton,
  Button,
  ActionMenu,
  DataTable,
  Column,
} from "@/components/ui";
import { Resume, ResumesResponse, User } from "@/types";

// ─── Upload Modal ──────────────────────────────────────────────────────────────
// A simple modal overlay — like a sliding drawer that covers the screen dimly
function UploadModal({ onClose }: { onClose: () => void }) {
  const [file, setFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const [success, setSuccess] = useState(false);

  async function handleUpload() {
    if (!file) return;
    setUploading(true);
    // Call mock upload endpoint
    await fetch("/api/candidates/upload", { method: "POST" });
    setUploading(false);
    setSuccess(true);
    setTimeout(onClose, 1200);
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm">
      <div className="bg-white rounded-2xl shadow-2xl w-full max-w-md mx-4 p-8 flex flex-col gap-5">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold text-gray-900">Subir Documento</h2>
          <button
            onClick={onClose}
            className="text-gray-400 hover:text-gray-600 cursor-pointer"
          >
            <svg
              className="w-5 h-5"
              fill="none"
              stroke="currentColor"
              viewBox="0 0 24 24"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M6 18L18 6M6 6l12 12"
              />
            </svg>
          </button>
        </div>

        {/* Drop zone */}
        <label className="flex flex-col items-center justify-center gap-3 border-2 border-dashed border-gray-200 rounded-xl py-10 cursor-pointer hover:border-[var(--ucb-purple)] hover:bg-purple-50/30 transition-all duration-200">
          <svg
            className="w-8 h-8 text-gray-300"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth={1.5}
              d="M7 16a4 4 0 01-.88-7.903A5 5 0 1115.9 6L16 6a5 5 0 011 9.9M15 13l-3-3m0 0l-3 3m3-3v12"
            />
          </svg>
          <span className="text-sm text-gray-400">
            {file ? file.name : "Haz clic o arrastra un archivo aquí"}
          </span>
          <input
            type="file"
            className="hidden"
            onChange={(e) => setFile(e.target.files?.[0] ?? null)}
          />
        </label>

        {success ? (
          <p className="text-center text-green-600 font-medium text-sm">
            ✓ Documento subido correctamente
          </p>
        ) : (
          <div className="flex gap-3">
            <Button variant="secondary" fullWidth onClick={onClose}>
              Cancelar
            </Button>
            <Button
              fullWidth
              loading={uploading}
              onClick={handleUpload}
              disabled={!file}
            >
              Subir
            </Button>
          </div>
        )}
      </div>
    </div>
  );
}

// ─── Main Page ─────────────────────────────────────────────────────────────────
export default function ResumesPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [resumes, setResumes] = useState<Resume[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [showUpload, setShowUpload] = useState(false);

  // Load user from localStorage — like reading the session badge at the door
  useEffect(() => {
    const stored = localStorage.getItem("user");
    if (!stored) {
      router.push("/auth/login");
      return;
    }
    setUser(JSON.parse(stored));
  }, [router]);

  // Fetch resumes from mock endpoint on mount
  useEffect(() => {
    async function load() {
      try {
        const res = await fetch("/api/resumes");
        const data: ResumesResponse = await res.json();
        setResumes(data.resumes);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  // Client-side search filter — like a spotlight narrowing on a stage
  const filtered = useMemo(() => {
    const q = search.toLowerCase();
    if (!q) return resumes;
    return resumes.filter(
      (r) =>
        r.candidateName.toLowerCase().includes(q) ||
        r.fileName.toLowerCase().includes(q),
    );
  }, [resumes, search]);

  // Status badge styling helper
  const getStatusStyles = (status: Resume["status"]) => {
    switch (status) {
      case "approved":
        return "bg-green-50 text-green-700 border border-green-200";
      case "reviewed":
        return "bg-blue-50 text-blue-700 border border-blue-200";
      case "pending":
        return "bg-yellow-50 text-yellow-700 border border-yellow-200";
      case "rejected":
        return "bg-red-50 text-red-700 border border-red-200";
      default:
        return "bg-gray-50 text-gray-700 border border-gray-200";
    }
  };

  const getStatusLabel = (status: Resume["status"]) => {
    const labels: Record<Resume["status"], string> = {
      approved: "Aprobado",
      reviewed: "Revisado",
      pending: "Pendiente",
      rejected: "Rechazado",
    };
    return labels[status];
  };

  // Column definitions — each is a "lens" that extracts one field from a Resume row
  const columns: Column<Resume>[] = [
    {
      key: "candidateName",
      header: "Candidato",
      render: (row) => (
        <span
          className="font-medium text-gray-800 truncate max-w-[200px] block"
          title={row.candidateName}
        >
          {row.candidateName}
        </span>
      ),
      width: "200px",
    },
    {
      key: "fileName",
      header: "Archivo",
      render: (row) => (
        <span
          className="text-gray-500 truncate max-w-[200px] block"
          title={row.fileName}
        >
          {row.fileName}
        </span>
      ),
      width: "250px",
    },
    {
      key: "uploadDate",
      header: "Fecha de Carga",
      render: (row) => (
        <span className="text-gray-500">
          {new Date(row.uploadDate).toLocaleDateString("es-ES")}
        </span>
      ),
      width: "150px",
    },
    {
      key: "status",
      header: "Estado",
      render: (row) => (
        <span
          className={`px-3 py-1 rounded-full text-xs font-medium ${getStatusStyles(
            row.status,
          )}`}
        >
          {getStatusLabel(row.status)}
        </span>
      ),
      width: "120px",
    },
    {
      key: "__actions__",
      header: "",
      render: (row) => (
        <div className="flex justify-end">
          <ActionMenu
            actions={[
              {
                label: "Ver documento",
                onClick: () => alert(`Ver: ${row.fileName}`),
              },
              {
                label: "Cambiar estado",
                onClick: () => alert(`Cambiar estado: ${row.candidateName}`),
              },
              {
                label: "Descargar",
                onClick: () => alert(`Descargar: ${row.fileName}`),
              },
              {
                label: "Eliminar",
                onClick: () => alert(`Eliminar: ${row.candidateName}`),
                danger: true,
              },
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
      {/* Page header */}
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900 tracking-tight">
          Hojas de Vida
        </h1>
        <Button onClick={() => setShowUpload(true)}>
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
          Subir Documento
        </Button>
      </div>

      {/* Search + filter bar */}
      <div className="flex gap-3 mb-5">
        <SearchBar
          value={search}
          onChange={setSearch}
          placeholder="Buscar por nombre o archivo..."
        />
        <FilterButton />
      </div>

      {/* Table */}
      {loading ? (
        <div className="flex items-center justify-center py-20 text-gray-400 text-sm">
          Cargando hojas de vida...
        </div>
      ) : (
        <DataTable<Resume>
          columns={columns}
          rows={filtered}
          keyField="id"
          emptyMessage="No se encontraron hojas de vida."
        />
      )}

      {/* Upload modal */}
      {showUpload && <UploadModal onClose={() => setShowUpload(false)} />}
    </AppShell>
  );
}
