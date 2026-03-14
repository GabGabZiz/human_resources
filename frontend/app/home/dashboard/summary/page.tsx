"use client";

import { useEffect, useState, useMemo } from "react";
import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import { Button } from "@/components/ui";
import { User } from "@/types";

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

function StatCard({
  title,
  value,
  change,
  positive = true,
  icon,
}: {
  title: string;
  value: string;
  change: string;
  positive?: boolean;
  icon: React.ReactNode;
}) {
  return (
    <div className="bg-white rounded-2xl border border-gray-200 shadow-sm px-5 py-4 min-h-[132px] flex flex-col justify-between">
      <div className="flex items-start justify-between gap-4">
        <h3 className="text-sm font-semibold text-gray-800 leading-5 max-w-[180px]">
          {title}
        </h3>
        <div className="shrink-0">{icon}</div>
      </div>

      <div className="text-4xl font-bold text-gray-900 leading-none tracking-tight">
        {value}
      </div>

      <div className="flex items-center gap-1 text-xs">
        <span className={positive ? "text-emerald-500" : "text-red-500"}>
          {positive ? "▲" : "▼"}
          {change}
        </span>
        <span className="text-gray-500">vs. año anterior</span>
      </div>
    </div>
  );
}

function Panel({
  title,
  children,
  className = "",
}: {
  title: string;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <div
      className={`bg-white rounded-2xl border border-gray-200 shadow-sm p-4 ${className}`}
    >
      <h3 className="text-xs font-semibold text-gray-800 mb-4">{title}</h3>
      {children}
    </div>
  );
}

function VerticalBarChart() {
  const data = [82, 66, 68, 50, 60, 63, 82, 66, 68, 82, 63, 45];
  const months = [
    "Jan",
    "Feb",
    "Mar",
    "Abr",
    "May",
    "Jun",
    "Jul",
    "Ago",
    "Sep",
    "Oct",
    "Nov",
    "Dec",
  ];
  const maxValue = Math.max(...data);
  const chartHeight = 120;
  const barWidth = 22;
  const gap = 20;
  const startX = 12;

  return (
    <div className="h-[210px]">
      <svg viewBox="0 0 520 210" className="h-full w-full">
        <defs>
          <linearGradient
            id="vertical-bars-gradient"
            x1="0"
            y1="0"
            x2="0"
            y2="1"
          >
            <stop offset="0%" stopColor="#6D5EF7" />
            <stop offset="100%" stopColor="#5D56E8" />
          </linearGradient>
        </defs>

        {data.map((value, index) => {
          const barHeight = (value / maxValue) * chartHeight;
          const x = startX + index * (barWidth + gap);
          const y = 138 - barHeight;

          return (
            <g key={months[index]}>
              <text
                x={x + barWidth / 2}
                y={y - 10}
                textAnchor="middle"
                fontSize="10"
                fontWeight="500"
                fill="#6b7280"
              >
                {value}
              </text>
              <rect
                x={x}
                y={y}
                width={barWidth}
                height={barHeight}
                rx="2"
                fill="url(#vertical-bars-gradient)"
              />
              <text
                x={x + barWidth / 2}
                y="164"
                textAnchor="middle"
                fontSize="10"
                fontWeight="500"
                fill="#6b7280"
              >
                {months[index]}
              </text>
            </g>
          );
        })}
      </svg>
    </div>
  );
}

function HorizontalBarChart() {
  const data = [
    { label: "A", value: 92 },
    { label: "B", value: 76 },
    { label: "C", value: 61 },
    { label: "D", value: 53 },
    { label: "E", value: 45 },
    { label: "F", value: 40 },
    { label: "G", value: 34 },
  ];

  return (
    <div className="w-full space-y-4 pt-2">
      {data.map((item) => (
        <div key={item.label} className="flex items-center gap-3">
          <span className="w-4 text-[11px] text-gray-600">{item.label}</span>
          <div className="h-9 min-w-0 flex-1 overflow-hidden rounded-sm bg-cyan-100/50">
            <div
              className="h-full rounded-r-sm bg-cyan-500"
              style={{ width: `${item.value}%` }}
            />
          </div>
        </div>
      ))}
    </div>
  );
}

function DonutChart() {
  const size = 144;
  const strokeWidth = 18;
  const radius = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * radius;
  const segments = [
    { color: "#14b8a6", value: 69 },
    { color: "#22c55e", value: 19 },
  ];
  let offset = 0;

  return (
    <div className="flex h-[210px] items-center justify-center">
      <div className="relative flex h-36 w-36 items-center justify-center">
        <svg
          viewBox={`0 0 ${size} ${size}`}
          className="h-full w-full -rotate-90"
        >
          <circle
            cx={size / 2}
            cy={size / 2}
            r={radius}
            fill="none"
            stroke="#e5e7eb"
            strokeWidth={strokeWidth}
          />
          {segments.map((segment) => {
            const segmentLength = (segment.value / 100) * circumference;
            const circle = (
              <circle
                key={segment.color}
                cx={size / 2}
                cy={size / 2}
                r={radius}
                fill="none"
                stroke={segment.color}
                strokeWidth={strokeWidth}
                strokeDasharray={`${segmentLength} ${circumference}`}
                strokeDashoffset={-offset}
                strokeLinecap="butt"
              />
            );
            offset += segmentLength;
            return circle;
          })}
        </svg>
        <div className="absolute inset-[22px] flex items-center justify-center rounded-full bg-white">
          <span className="text-3xl font-bold text-gray-800">25</span>
        </div>
      </div>
    </div>
  );
}

function AreaChart() {
  const months = [
    "Jan",
    "Feb",
    "Mar",
    "Abr",
    "May",
    "Jun",
    "Jul",
    "Ago",
    "Sep",
    "Oct",
    "Nov",
    "Dec",
  ];

  return (
    <div className="h-[210px] relative overflow-hidden rounded-xl bg-white">
      <svg viewBox="0 0 600 220" className="w-full h-full">
        <path
          d="M0,120 L55,150 L110,145 L165,170 L220,110 L275,160 L330,80 L385,120 L440,150 L495,70 L550,145 L600,165 L600,220 L0,220 Z"
          fill="#C7B5F9"
          opacity="0.9"
        />
        <path
          d="M0,95 L55,135 L110,150 L165,185 L220,120 L275,140 L330,95 L385,130 L440,145 L495,105 L550,155 L600,155 L600,220 L0,220 Z"
          fill="#7DB8FF"
          opacity="0.85"
        />
      </svg>

      <div className="absolute top-2 left-3 flex items-center gap-4 text-[10px] text-gray-500">
        <div className="flex items-center gap-1">
          <span className="w-2 h-2 rounded-full bg-blue-500" />
          <span>Actual</span>
        </div>
        <div className="flex items-center gap-1">
          <span className="w-2 h-2 rounded-full bg-purple-300" />
          <span>Anterior</span>
        </div>
      </div>

      <div className="absolute bottom-2 left-0 right-0 grid grid-cols-12 text-[11px] text-gray-500 px-3">
        {months.map((m) => (
          <span key={m} className="text-center">
            {m}
          </span>
        ))}
      </div>
    </div>
  );
}

function SmallHorizontalBars() {
  const data = [
    { label: "Fase 1", value: 95 },
    { label: "Fase 2", value: 78 },
    { label: "Fase 3", value: 70 },
    { label: "Fase 4", value: 61 },
  ];
  const svgWidth = 360;
  const svgHeight = 400;
  const labelX = 0;
  const startX = 84;
  const rightPadding = 10;
  const topPadding = 14;
  const bottomPadding = 8;
  const rowGap = (svgHeight - topPadding - bottomPadding) / data.length;
  const barHeight = 28;
  const trackWidth = svgWidth - startX - rightPadding;

  return (
    <div className="h-[220px]">
      <svg viewBox={`0 0 ${svgWidth} ${svgHeight}`} className="h-full w-full">
        {data.map((item, index) => {
          const y = topPadding + index * rowGap + (rowGap - barHeight) / 2;
          const fillWidth = (item.value / 100) * trackWidth;

          return (
            <g key={item.label}>
              <text
                x={labelX}
                y={y + barHeight / 2 + 4}
                fontSize="16"
                fontWeight="600"
                fill="#334155"
              >
                {item.label}
              </text>

              <rect
                x={startX}
                y={y}
                width={trackWidth}
                height={barHeight}
                rx="2"
                fill="#e0f2fe"
              />

              <rect
                x={startX}
                y={y}
                width={fillWidth}
                height={barHeight}
                rx="2"
                fill="#0ea5e9"
              />
            </g>
          );
        })}
      </svg>
    </div>
  );
}

function IconDatabase() {
  return (
    <svg
      className="w-5 h-5 text-fuchsia-500"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
    >
      <ellipse cx="12" cy="5" rx="6" ry="3" strokeWidth="1.8" />
      <path d="M6 5v6c0 1.7 2.7 3 6 3s6-1.3 6-3V5" strokeWidth="1.8" />
      <path d="M6 11v6c0 1.7 2.7 3 6 3s6-1.3 6-3v-6" strokeWidth="1.8" />
    </svg>
  );
}

function IconClock() {
  return (
    <svg
      className="w-5 h-5 text-fuchsia-500"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
    >
      <circle cx="12" cy="13" r="7" strokeWidth="1.8" />
      <path d="M12 9v4l2.5 2" strokeWidth="1.8" strokeLinecap="round" />
      <path d="M9 3h6" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
}

function IconTrend() {
  return (
    <svg
      className="w-5 h-5 text-sky-500"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
    >
      <path d="M4 17V7" strokeWidth="1.8" strokeLinecap="round" />
      <path d="M10 17V11" strokeWidth="1.8" strokeLinecap="round" />
      <path d="M16 17V4" strokeWidth="1.8" strokeLinecap="round" />
      <path d="M4 17h16" strokeWidth="1.8" strokeLinecap="round" />
      <path
        d="M14 8l2-4 4 2"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

function IconUsers() {
  return (
    <svg
      className="w-5 h-5 text-emerald-500"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
    >
      <path
        d="M16 19c0-2.2-1.8-4-4-4s-4 1.8-4 4"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
      <circle cx="12" cy="9" r="3" strokeWidth="1.8" />
      <path
        d="M5 19c0-1.7 1-3.1 2.4-3.7"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
      <path
        d="M19 19c0-1.7-1-3.1-2.4-3.7"
        strokeWidth="1.8"
        strokeLinecap="round"
      />
      <path d="M17 6.5a2.5 2.5 0 1 1 0 5" strokeWidth="1.8" />
      <path d="M7 6.5a2.5 2.5 0 1 0 0 5" strokeWidth="1.8" />
    </svg>
  );
}

// ─── Main Page ─────────────────────────────────────────────────────────────────
export default function CandidatosPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);

  // Load user from localStorage — like reading the session badge at the door
  useEffect(() => {
    const stored = localStorage.getItem("user");
    if (!stored) {
      router.push("/auth/login");
      return;
    }
    setUser(JSON.parse(stored));
  }, [router]);

  const stats = useMemo(
    () => [
      {
        title: "Ponderación por certificaciones relevantes",
        value: "1234",
        change: "15%",
        positive: true,
        icon: <IconDatabase />,
      },
      {
        title: "Tiempo estimado para cerrar la vacante",
        value: "45600",
        change: "15%",
        positive: true,
        icon: <IconClock />,
      },
      {
        title: "Vacantes con pocas postulaciones",
        value: "45600",
        change: "16%",
        positive: false,
        icon: <IconTrend />,
      },
      {
        title: "Entrevistas no calificadas aún",
        value: "12.300",
        change: "15%",
        positive: true,
        icon: <IconUsers />,
      },
    ],
    [],
  );

  if (!user) return null;

  return (
    <AppShell user={user}>
      {/* Page header */}
      <div className="flex items-center justify-between mb-4">
        <h1 className="text-2xl font-bold text-gray-900 tracking-tight">
          Dashboard
        </h1>
      </div>

      {/* Stats grid */}
      <div className="flex flex-nowrap gap-4 mb-4 overflow-x-auto pb-1">
        {stats.map((stat) => (
          <div key={stat.title} className="min-w-[250px] flex-1">
            <StatCard {...stat} />
          </div>
        ))}
      </div>

      {/* Analytics panels */}
      <div className="flex flex-nowrap gap-4 overflow-x-auto pb-1">
        <div className="min-w-[280px] w-[32%] rounded-2xl border border-gray-200 bg-white p-4 shadow-sm">
          <h3 className="text-sm font-semibold text-gray-800 leading-5 max-w-[180px]">
            Vacantes proximas a cerrar
          </h3>
          <div className="-mb-1 flex items-center gap-4">
            <span className="flex items-center gap-1">
              <span className="h-2 w-2 rounded-full bg-indigo-500" />x
            </span>
            <span className="flex items-center gap-1">
              <span className="h-2 w-2 rounded-full bg-cyan-500" />y
            </span>
          </div>
          <DonutChart />
        </div>

        <div className="min-w-[520px] flex-1 rounded-2xl border border-gray-200 bg-white p-4 shadow-sm">
          <h3 className="text-sm font-semibold text-gray-800 leading-5 max-w-[180px]">
            Tiempo promedio en cada etapa del proceso
          </h3>
          <AreaChart />
        </div>
      </div>
      {/* Padding between sections */}
      <div className="h-4" />

      {/* Additional analytics */}
      <div className="mt-4 flex flex-nowrap items-start gap-4 overflow-x-auto pb-1">
        <div className="min-w-[420px] flex-1 rounded-2xl border border-gray-200 bg-white p-4 shadow-sm">
          <h3 className="text-sm font-semibold text-gray-800 leading-5 max-w-[180px]">
            Puntaje historico de desempeño
          </h3>
          <VerticalBarChart />
        </div>

        <div className="min-w-[320px] w-[45%] rounded-2xl border border-gray-200 bg-white p-4 shadow-sm">
          <h3 className="text-sm font-semibold text-gray-800 leading-5 max-w-[180px]">
            Candidatos con documentacion incompleta
          </h3>
          <SmallHorizontalBars />
        </div>
      </div>
    </AppShell>
  );
}
