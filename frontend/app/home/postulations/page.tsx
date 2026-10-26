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
import { Postulation, PostulationsResponse, User } from "@/types";

// ─── Main Page ─────────────────────────────────────────────────────────────────
export default function PostulationsPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [postulations, setPostulations] = useState<Postulation[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");

  // Load user from localStorage — like reading the session badge at the door
  useEffect(() => {
    const stored = localStorage.getItem("user");
    if (!stored) {
      router.push("/auth/login");
      return;
    }
    setUser(JSON.parse(stored));
  }, [router]);

  // Fetch postulations from mock endpoint on mount
  useEffect(() => {
    async function load() {
      try {
        const res = await fetch("/api/postulations");
        const data: PostulationsResponse = await res.json();
        setPostulations(data.postulations);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  // Client-side search filter — like a spotlight narrowing on a stage
  const filtered = useMemo(() => {
    const q = search.toLowerCase();
    if (!q) return postulations;
    return postulations.filter(
      (p) =>
        p.candidateName.toLowerCase().includes(q) ||
        p.convocatoryTitle.toLowerCase().includes(q),
    );
  }, [postulations, search]);

  // Status badge styling helper
  const getStatusStyles = (status: Postulation["status"]) => {
    switch (status) {
      case "approved":
        return "bg-green-50 text-green-700 border border-green-200";
      case "in_review":
        return "bg-blue-50 text-blue-700 border border-blue-200";
      case "pending":
        return "bg-yellow-50 text-yellow-700 border border-yellow-200";
      case "rejected":
        return "bg-red-50 text-red-700 border border-red-200";
      default:
        return "bg-gray-50 text-gray-700 border border-gray-200";
    }
  };

  const getStatusLabel = (status: Postulation["status"]) => {
    const labels: Record<Postulation["status"], string> = {
      approved: "Aprobado",
      in_review: "En Revisión",
      pending: "Pendiente",
      rejected: "Rechazado",
    };
    return labels[status];
  };

  // Column definitions — each is a "lens" that extracts one field from a Postulation row
  const columns: Column<Postulation>[] = [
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
      key: "convocatoryTitle",
      header: "Convocatoria",
      render: (row) => (
        <span
          className="text-gray-500 truncate max-w-[250px] block"
          title={row.convocatoryTitle}
        >
          {row.convocatoryTitle}
        </span>
      ),
      width: "300px",
    },
    {
      key: "applicationDate",
      header: "Fecha de Postulación",
      render: (row) => (
        <span className="text-gray-500">
          {new Date(row.applicationDate).toLocaleDateString("es-ES")}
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
                label: "Ver detalles",
                onClick: () => router.push(`/home/postulations/${row.id}`),
              },
              {
                label: "Cambiar estado",
                onClick: () => router.push(`/home/postulations/${row.id}?action=stage`),
              },
              {
                label: "Ver currículo",
                onClick: () => router.push(`/home/candidates?search=${encodeURIComponent(row.candidateName)}`),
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
          Postulaciones
        </h1>
        <Button onClick={() => router.push("/home/postulations/intake")}>
          <span aria-hidden="true" className="text-lg leading-none">+</span>
          Ingresar postulaciones
        </Button>
      </div>

      {/* Search + filter bar */}
      <div className="flex gap-3 mb-5">
        <SearchBar
          value={search}
          onChange={setSearch}
          placeholder="Buscar por candidato o convocatoria..."
        />
        <FilterButton />
      </div>

      {/* Table */}
      {loading ? (
        <div className="flex items-center justify-center py-20 text-gray-400 text-sm">
          Cargando postulaciones...
        </div>
      ) : (
        <DataTable<Postulation>
          columns={columns}
          rows={filtered}
          keyField="id"
          emptyMessage="No se encontraron postulaciones."
        />
      )}
    </AppShell>
  );
}
