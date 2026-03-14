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
import { Log, LogsResponse, User } from "@/types";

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
    await fetch("/api/logs/upload", { method: "POST" });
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
export default function LogsPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [logs, setLogs] = useState<Log[]>([]);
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

  // Fetch logs from mock endpoint on mount
  useEffect(() => {
    async function load() {
      try {
        const res = await fetch("/api/logs");
        const data: LogsResponse = await res.json();
        setLogs(data.logs);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  // Client-side search filter — like a spotlight narrowing on a stage
  const filtered = useMemo(() => {
    const q = search.toLowerCase();
    if (!q) return logs;
    return logs.filter(
      (l) =>
        l.user.toLowerCase().includes(q) ||
        l.action.toLowerCase().includes(q) ||
        l.module.toLowerCase().includes(q) ||
        l.status.toLowerCase().includes(q),
    );
  }, [logs, search]);

  // Column definitions — each is a "lens" that extracts one field from a Log row
  const columns: Column<Log>[] = [
    {
      key: "timestamp",
      header: "Fecha y Hora",
      render: (row) => (
        <span className="text-gray-700">
          {new Date(row.timestamp).toLocaleString("es-ES")}
        </span>
      ),
      width: "200px",
    },
    {
      key: "user",
      header: "Usuario",
      render: (row) => (
        <span
          className="font-medium text-gray-800 truncate max-w-[180px] block"
          title={row.user}
        >
          {row.user}
        </span>
      ),
      width: "200px",
    },
    {
      key: "action",
      header: "Accion",
      render: (row) => (
        <span
          className="text-gray-700 truncate max-w-[220px] block"
          title={row.action}
        >
          {row.action}
        </span>
      ),
      width: "250px",
    },
    { key: "module", header: "Modulo", width: "180px" },
    {
      key: "status",
      header: "Estado",
      render: (row) => {
        const styles = {
          success: "bg-green-100 text-green-700",
          warning: "bg-amber-100 text-amber-700",
          error: "bg-red-100 text-red-700",
        };

        const labels = {
          success: "Exito",
          warning: "Advertencia",
          error: "Error",
        };

        return (
          <span
            className={`inline-flex items-center rounded-full px-3 py-1 text-xs font-semibold ${styles[row.status]}`}
          >
            {labels[row.status]}
          </span>
        );
      },
      width: "140px",
    },
    {
      key: "__actions__",
      header: "",
      render: (row) => (
        <div className="flex justify-end">
          <ActionMenu
            actions={[
              {
                label: "Ver detalle",
                onClick: () => alert(`Detalle: ${row.action}`),
              },
              {
                label: "Copiar ID",
                onClick: () => navigator.clipboard.writeText(row.id),
              },
              {
                label: "Eliminar",
                onClick: () => alert(`Eliminar: ${row.id}`),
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
          Logs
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
          placeholder="Buscar por usuario, accion, modulo o estado..."
        />
        <FilterButton />
      </div>

      {/* Table */}
      {loading ? (
        <div className="flex items-center justify-center py-20 text-gray-400 text-sm">
          Cargando logs...
        </div>
      ) : (
        <DataTable<Log>
          columns={columns}
          rows={filtered}
          keyField="id"
          emptyMessage="No se encontraron logs."
        />
      )}

      {/* Upload modal */}
      {showUpload && <UploadModal onClose={() => setShowUpload(false)} />}
    </AppShell>
  );
}
