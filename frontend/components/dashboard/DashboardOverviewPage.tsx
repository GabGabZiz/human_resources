"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import { Button, EmptyState, ErrorState, TableSkeleton } from "@/components/ui";
import { DashboardAreaChart, DashboardBarPoint, DashboardCallOption, DashboardComplianceChart, DashboardMetrics, DashboardResponse } from "@/types";

export default function DashboardOverviewPage() { return <RequireAuth><DashboardOverviewContent /></RequireAuth>; }

function DashboardOverviewContent() {
  const { user } = useAuth();
  const router = useRouter();
  const [convocatories, setConvocatories] = useState<DashboardCallOption[]>([]);
  const [convocatory, setConvocatory] = useState("");
  const [period, setPeriod] = useState("90");
  const [metrics, setMetrics] = useState<DashboardMetrics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const query = new URLSearchParams({ period });
      if (convocatory) query.set("convocatory", convocatory);
      const response = await fetch(`/api/dashboard/summary?${query.toString()}`, { cache: "no-store" });
      const data = (await response.json()) as DashboardResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar los indicadores.");
      setConvocatories(data.convocatories); setMetrics(data.metrics);
      if (!convocatory && data.metrics) setConvocatory(data.metrics.callId);
    } catch (loadError) { setError(loadError instanceof Error ? loadError.message : "No fue posible cargar los indicadores."); }
    finally { setLoading(false); }
  }, [convocatory, period]);

  useEffect(() => { void load(); }, [load]);

  if (!user) return null;
  return <AppShell user={user} pageTitle="Resumen del proceso"><div className="mx-auto max-w-7xl"><div className="mb-4 flex flex-col justify-between gap-4 lg:flex-row lg:items-end"><div><h1 className="text-2xl font-bold text-gray-900">Dashboard por convocatoria</h1><p className="mt-1 text-sm text-gray-500">Indicadores calculados desde la base de datos del proceso de reclutamiento.</p></div><div className="flex flex-col gap-3 sm:flex-row"><select aria-label="Convocatoria" value={convocatory} onChange={(event) => setConvocatory(event.target.value)} className="max-w-sm rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600">{convocatories.map((item) => <option key={item.id} value={item.id}>{item.title.replace("Convocatoria para ", "")}</option>)}</select><select aria-label="Periodo" value={period} onChange={(event) => setPeriod(event.target.value)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"><option value="30">Últimos 30 días</option><option value="90">Últimos 90 días</option><option value="all">Todo el proceso</option></select></div></div>{loading ? <TableSkeleton rows={7} /> : null}{!loading && error ? <ErrorState message={error} onRetry={load} /> : null}{!loading && !error && metrics ? <>{metrics.totalApplicants === 0 ? <EmptyDashboard metrics={metrics} onOpenConvocatory={() => router.push("/home/convocatory")} /> : <><div className="mb-3 flex flex-wrap items-center justify-between gap-2 text-xs text-gray-400"><span>{metrics.periodLabel}</span><span>Actualizado: {new Date(metrics.updatedAt).toLocaleString("es-BO")}</span></div><div className="mb-4 flex flex-nowrap gap-4 overflow-x-auto pb-1"><div className="min-w-[250px] flex-1"><MetricCard label="Postulantes" value={String(metrics.totalApplicants)} detail="Registrados en la convocatoria" /></div><div className="min-w-[250px] flex-1"><MetricCard label="Tiempo promedio" value={metrics.averageProcessTimeLabel} detail="Desde el registro hasta el estado actual" /></div><div className="min-w-[250px] flex-1"><MetricCard label="Documentación incompleta" value={String(metrics.incompleteDocuments)} detail="Postulaciones sin documentos adjuntos" warning={metrics.incompleteDocuments > 0} /></div><div className="min-w-[250px] flex-1"><MetricCard label="Cumplimiento documental" value={metrics.complianceLabel} detail="Expedientes con documentación adjunta" /></div></div><DashboardCharts metrics={metrics} /><div className="mt-5 grid grid-cols-1 gap-5 xl:grid-cols-3"><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm xl:col-span-2"><div className="flex items-start justify-between gap-4"><div><h2 className="font-bold text-gray-900">Embudo del proceso</h2><p className="mt-1 text-sm text-gray-500">Avance real de las postulaciones en la convocatoria.</p></div><Button size="sm" variant="ghost" onClick={() => router.push("/home/postulations")}>Ver postulaciones</Button></div><div className="mt-6 space-y-4">{metrics.stages.map((stage) => <button key={stage.stage} type="button" onClick={() => router.push("/home/postulations")} className="block w-full text-left"><div className="mb-1.5 flex items-center justify-between text-sm"><span className="font-semibold text-gray-700">{stage.label}</span><span className="text-gray-500">{stage.count} · {stage.conversionLabel}</span></div><div className="h-9 overflow-hidden rounded-lg bg-gray-100"><div className="flex h-full items-center rounded-lg bg-[var(--ucb-purple)] px-3 text-xs font-semibold text-white transition-all" style={{ width: `${stage.visualPercent}%`, minWidth: stage.count ? "72px" : "0" }}>{stage.count ? `${stage.count} candidatos` : ""}</div></div></button>)}</div></section><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Documentación pendiente</h2><p className="mt-1 text-sm text-gray-500">Expedientes sin documentos adjuntos.</p><div className="mt-5 space-y-3">{metrics.incompleteItems.length === 0 ? <p className="rounded-xl bg-gray-50 p-5 text-center text-sm text-gray-400">No hay expedientes pendientes.</p> : metrics.incompleteItems.map((item) => <button key={item.postulationId} type="button" onClick={() => router.push(`/home/postulations/${item.postulationId}`)} className="w-full rounded-xl border border-gray-100 p-3 text-left hover:border-purple-200"><p className="text-sm font-semibold text-gray-800">{item.candidateName}</p><p className="mt-1 text-xs leading-5 text-amber-600">Falta: {item.missing.join(", ")}</p></button>)}</div></section></div><section className="mt-5 overflow-hidden rounded-2xl border border-gray-100 bg-white shadow-sm"><div className="border-b border-gray-100 p-5"><h2 className="font-bold text-gray-900">Seguimiento por etapa</h2><p className="mt-1 text-sm text-gray-500">Tiempos transcurridos y casos fuera del plazo de referencia.</p></div><div className="overflow-x-auto"><table className="w-full min-w-[720px] text-left text-sm"><thead className="bg-gray-50 text-xs uppercase tracking-wide text-gray-400"><tr><th className="px-5 py-3">Etapa</th><th className="px-5 py-3">Cantidad</th><th className="px-5 py-3">Tiempo promedio</th><th className="px-5 py-3">Vencidos</th><th className="px-5 py-3">Responsable</th></tr></thead><tbody className="divide-y divide-gray-100">{metrics.stages.map((stage) => <tr key={stage.stage}><td className="px-5 py-4 font-semibold text-gray-800">{stage.label}</td><td className="px-5 py-4 text-gray-600">{stage.count}</td><td className="px-5 py-4 text-gray-600">{stage.averageDaysLabel}</td><td className="px-5 py-4"><span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${stage.overdue ? "bg-red-50 text-red-700" : "bg-green-50 text-green-700"}`}>{stage.overdue}</span></td><td className="px-5 py-4 text-gray-600">{stage.responsible}</td></tr>)}</tbody></table></div></section></>}</> : null}</div></AppShell>;
}

function DashboardCharts({ metrics }: { metrics: DashboardMetrics }) {
  return <><div className="flex flex-nowrap gap-4 overflow-x-auto pb-1"><section className="min-w-[280px] w-[28%] rounded-2xl border border-gray-200 bg-white p-4 shadow-sm"><h2 className="max-w-[180px] text-sm font-semibold leading-5 text-gray-800">Cumplimiento documental</h2><p className="mt-1 text-xs text-gray-400">Expedientes con documentación adjunta</p><DonutChart data={metrics.complianceChart} /></section><section className="min-w-[280px] w-[28%] rounded-2xl border border-gray-200 bg-white p-4 shadow-sm"><h2 className="max-w-[220px] text-sm font-semibold leading-5 text-gray-800">Cumplimiento de requisitos mínimos</h2><p className="mt-1 text-xs text-gray-400">Perfil mínimo {metrics.minimumProfileCompletion.toFixed(0)}% · promedio {metrics.averageProfileCompletionLabel}</p><DonutChart data={metrics.minimumRequirementsChart} /></section><section className="min-w-[520px] flex-1 rounded-2xl border border-gray-200 bg-white p-4 shadow-sm"><h2 className="max-w-[240px] text-sm font-semibold leading-5 text-gray-800">Tiempo promedio en cada etapa del proceso</h2><p className="mt-1 text-xs text-gray-400">Periodo actual frente al anterior</p><AreaChart data={metrics.stageTimeChart} /></section></div><div className="h-4" /><div className="mt-4 flex flex-nowrap items-start gap-4 overflow-x-auto pb-1"><section className="min-w-[420px] flex-1 rounded-2xl border border-gray-200 bg-white p-4 shadow-sm"><h2 className="max-w-[220px] text-sm font-semibold leading-5 text-gray-800">Postulaciones recibidas por mes</h2><p className="mt-1 text-xs text-gray-400">Ingresos registrados durante el periodo</p><VerticalBarChart data={metrics.monthlyApplications} /></section><section className="min-w-[320px] w-[45%] rounded-2xl border border-gray-200 bg-white p-4 shadow-sm"><h2 className="max-w-[220px] text-sm font-semibold leading-5 text-gray-800">Candidatos con documentación incompleta</h2><p className="mt-1 text-xs text-gray-400">Distribución por etapa</p><HorizontalBarChart data={metrics.incompleteByStage} /></section></div><DashboardCapabilities metrics={metrics} /></>;
}

function DashboardCapabilities({ metrics }: { metrics: DashboardMetrics }) {
  const router = useRouter();
  const canWrite = useCanWrite();
  const stageCount = (stage: DashboardMetrics["stages"][number]["stage"]) =>
    metrics.stages.find((item) => item.stage === stage)?.count ?? 0;
  const signals = [
    {
      label: "Perfiles que cumplen",
      value: `${metrics.candidatesMeetingMinimum}/${metrics.totalApplicants}`,
      detail: `Mínimo ${metrics.minimumProfileCompletion.toFixed(0)}%`,
      tone: "bg-emerald-50 text-emerald-700",
    },
    {
      label: "Expedientes completos",
      value: String(Math.max(0, metrics.totalApplicants - metrics.incompleteDocuments)),
      detail: `${metrics.incompleteDocuments} requieren respaldo`,
      tone: "bg-blue-50 text-blue-700",
    },
    {
      label: "Preseleccionados",
      value: String(stageCount("preselection")),
      detail: "Disponibles para evaluación y terna",
      tone: "bg-purple-50 text-purple-700",
    },
    {
      label: "Con decisión",
      value: String(stageCount("decision")),
      detail: `${stageCount("trio")} llegaron a terna`,
      tone: "bg-amber-50 text-amber-700",
    },
  ];
  const actions = [
    ...(canWrite ? [{ title: "Importar hoja de vida", description: "Extraer automáticamente el formulario UCB en PDF.", href: "/home/resumes", icon: "⇧" }] : []),
    { title: "Gestionar postulaciones", description: "Revisar etapas, etiquetas, documentos y trazabilidad.", href: "/home/postulations", icon: "◎" },
    { title: "Evaluar y rankear", description: "Calificar candidatos y comparar su completitud.", href: "/home/evaluations", icon: "★" },
    { title: "Revisar ternas", description: "Consultar fortalezas, debilidades y exportar el PDF.", href: "/home/trios", icon: "◈" },
  ];
  return <div className="mt-5 grid grid-cols-1 gap-5 xl:grid-cols-[1.35fr_.9fr]"><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><div><h2 className="font-bold text-gray-900">Vista ejecutiva de la convocatoria</h2><p className="mt-1 text-sm text-gray-500">Lectura rápida de calidad, avance y preparación para la toma de decisiones.</p></div><div className="mt-5 grid grid-cols-2 gap-3 lg:grid-cols-4">{signals.map((signal) => <article key={signal.label} className="rounded-xl border border-gray-100 p-4"><span className={`inline-flex rounded-lg px-2 py-1 text-[11px] font-bold ${signal.tone}`}>{signal.label}</span><p className="mt-3 text-3xl font-bold text-gray-900">{signal.value}</p><p className="mt-2 text-xs leading-5 text-gray-500">{signal.detail}</p></article>)}</div><div className="mt-5 rounded-xl bg-slate-50 p-4 text-sm leading-6 text-gray-600"><strong className="text-gray-800">Lectura sugerida:</strong> {metrics.minimumRequirementsLabel} de los candidatos alcanza el mínimo de perfil y {metrics.complianceLabel} cuenta con respaldo documental. El embudo registra {stageCount("preselection")} preseleccionados, {stageCount("trio")} candidatos en ternas y {stageCount("decision")} decisiones.</div></section><section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Acciones rápidas</h2><p className="mt-1 text-sm text-gray-500">Explora los flujos principales implementados.</p><div className="mt-4 space-y-2">{actions.map((action) => <button key={action.href} type="button" onClick={() => router.push(action.href)} className="flex w-full items-center gap-3 rounded-xl border border-gray-100 p-3 text-left transition hover:border-purple-200 hover:bg-purple-50/40"><span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-purple-50 text-lg font-bold text-[var(--ucb-purple)]">{action.icon}</span><span className="min-w-0"><strong className="block text-sm text-gray-800">{action.title}</strong><span className="mt-0.5 block text-xs leading-5 text-gray-500">{action.description}</span></span><span className="ml-auto text-gray-300">›</span></button>)}</div></section></div>;
}

function DonutChart({ data }: { data: DashboardComplianceChart }) {
  return <div className="flex min-h-56 flex-col items-center justify-center gap-5 sm:flex-row"><div className="relative h-40 w-40"><svg viewBox="0 0 120 120" className="h-full w-full -rotate-90" role="img" aria-label={`${data.completeLabel}: ${data.completePercent}%; ${data.incompleteLabel}: ${data.incompletePercent}%`}><circle cx="60" cy="60" r="46" fill="none" stroke="#e5e7eb" strokeWidth="16" /><circle cx="60" cy="60" r="46" pathLength="100" fill="none" stroke="#14b8a6" strokeWidth="16" strokeDasharray={`${data.completePercent} ${data.incompletePercent}`} /></svg><div className="absolute inset-0 flex items-center justify-center text-2xl font-bold text-gray-800">{data.centerLabel}</div></div><div className="space-y-3 text-sm"><p className="flex items-center gap-2 text-gray-600"><span className="h-3 w-3 rounded-full bg-teal-500" />{data.completeLabel}: {data.completePercent}%</p><p className="flex items-center gap-2 text-gray-600"><span className="h-3 w-3 rounded-full bg-gray-200" />{data.incompleteLabel}: {data.incompletePercent}%</p></div></div>;
}

function AreaChart({ data }: { data: DashboardAreaChart }) {
  return <div><div className="mb-3 flex gap-4 text-xs text-gray-500"><span className="flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-blue-500" />Actual</span><span className="flex items-center gap-1"><span className="h-2 w-2 rounded-full bg-purple-300" />Anterior</span></div><svg viewBox="0 0 580 190" className="h-44 w-full" role="img" aria-label="Tiempo promedio por etapa"><polygon points={data.previousAreaPoints} fill="#c7b5f9" opacity="0.65" /><polygon points={data.currentAreaPoints} fill="#7db8ff" opacity="0.7" /><polyline points={data.previousPoints} fill="none" stroke="#a78bfa" strokeWidth="3" /><polyline points={data.currentPoints} fill="none" stroke="#3b82f6" strokeWidth="3" /></svg><div className="grid text-center text-[10px] text-gray-400" style={{ gridTemplateColumns: `repeat(${data.labels.length}, minmax(0, 1fr))` }}>{data.labels.map((label) => <span key={label} className="truncate px-1" title={label}>{label}</span>)}</div></div>;
}

function VerticalBarChart({ data }: { data: DashboardBarPoint[] }) {
  if (data.length === 0) return <div className="flex h-[210px] items-center justify-center text-sm text-gray-400">No hay postulaciones en este periodo.</div>;
  const chartHeight = 120;
  const baseY = 150;
  const barWidth = 36;
  const gap = 42;
  const startX = 36;
  return <div className="h-[210px]"><svg viewBox="0 0 520 210" className="h-full w-full" role="img" aria-label="Postulaciones recibidas por mes"><defs><linearGradient id="monthly-applications-gradient" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#6D5EF7" /><stop offset="100%" stopColor="#5D56E8" /></linearGradient></defs><line x1="18" y1={baseY} x2="502" y2={baseY} stroke="#e5e7eb" strokeWidth="1" />{data.map((item, index) => { const height = item.visualPercent / 100 * chartHeight; const x = startX + index * (barWidth + gap); const y = baseY - height; return <g key={item.label}><text x={x + barWidth / 2} y={y - 9} textAnchor="middle" fontSize="11" fontWeight="600" fill="#6b7280">{item.valueLabel}</text><rect x={x} y={y} width={barWidth} height={height} rx="3" fill="url(#monthly-applications-gradient)" /><text x={x + barWidth / 2} y="174" textAnchor="middle" fontSize="11" fontWeight="500" fill="#6b7280">{item.label}</text></g>; })}</svg></div>;
}

function HorizontalBarChart({ data }: { data: DashboardBarPoint[] }) {
  return <div className="space-y-5 py-2">{data.map((item) => <div key={item.label} className="grid grid-cols-[90px_1fr_30px] items-center gap-3"><span className="truncate text-xs font-medium text-gray-600" title={item.label}>{item.label}</span><div className="h-8 overflow-hidden rounded bg-cyan-50"><div className="h-full rounded-r bg-cyan-500" style={{ width: `${item.visualPercent}%` }} /></div><span className="text-xs font-bold text-gray-500">{item.valueLabel}</span></div>)}</div>;
}

function MetricCard({ label, value, detail, warning = false }: { label: string; value: string; detail: string; warning?: boolean }) { return <article className="flex min-h-[132px] flex-col justify-between rounded-2xl border border-gray-200 bg-white px-5 py-4 shadow-sm"><div className="flex items-start justify-between gap-4"><h2 className="max-w-[180px] text-sm font-semibold leading-5 text-gray-800">{label}</h2><MetricIcon label={label} warning={warning} /></div><p className="text-4xl font-bold leading-none tracking-tight text-gray-900">{value}</p><p className={`text-xs ${warning ? "text-amber-600" : "text-gray-500"}`}>{detail}</p></article>; }
function MetricIcon({ label, warning }: { label: string; warning: boolean }) { const color = warning ? "text-amber-500" : label === "Postulantes" ? "text-emerald-500" : label === "Tiempo promedio" ? "text-fuchsia-500" : label === "Cumplimiento mínimo" ? "text-sky-500" : "text-indigo-500"; return <svg className={`h-5 w-5 shrink-0 ${color}`} viewBox="0 0 24 24" fill="none" stroke="currentColor" aria-hidden="true"><circle cx="12" cy="12" r="8" strokeWidth="1.8" /><path d="M8 13l2.5 2.5L16 9M12 4v2M20 12h-2M12 20v-2M4 12h2" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" /></svg>; }
function EmptyDashboard({ metrics, onOpenConvocatory }: { metrics: DashboardMetrics; onOpenConvocatory: () => void }) { return <div><div className="mb-3 text-xs text-gray-400">Actualizado: {new Date(metrics.updatedAt).toLocaleString("es-BO")}</div><EmptyState title="Aún no hay datos para esta convocatoria" description="Los indicadores aparecerán cuando existan postulaciones registradas en el proceso." action={<Button onClick={onOpenConvocatory}>Revisar convocatoria</Button>} /></div>; }
