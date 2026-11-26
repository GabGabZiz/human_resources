import { DashboardFunnelStage, DashboardMetrics, DashboardResponse } from "@/types";

interface BackendCallOption { id: number; title: string }
interface BackendStageMetric { stage: DashboardFunnelStage; label: string; count: number; conversionPercent: number; averageDays: number; overdue: number; responsible: string }
interface BackendCountPoint { label: string; count: number }
interface BackendStageTime { label: string; currentDays: number; previousDays: number }
interface BackendMetrics {
  callId: number;
  callTitle: string;
  updatedAt: string;
  periodLabel: string;
  totalApplicants: number;
  averageProcessDays: number;
  incompleteDocuments: number;
  compliancePercent: number;
  candidatesMeetingMinimum: number;
  candidatesMeetingMinimumPercent: number;
  minimumProfileCompletion: number;
  averageProfileCompletion: number;
  stages: BackendStageMetric[];
  incompleteItems: Array<{ postulationId: number; candidateName: string; missing: string[] }>;
  monthlyApplications: BackendCountPoint[];
  stageTimes: BackendStageTime[];
  incompleteByStage: BackendCountPoint[];
}

export interface BackendDashboardResponse {
  convocatories: BackendCallOption[];
  metrics: BackendMetrics | null;
}

function formatDays(value: number) {
  if (!Number.isFinite(value)) return "Sin datos";
  return `${value.toLocaleString("es-BO", { maximumFractionDigits: 1 })} días`;
}

function toAreaChart(values: BackendStageTime[]) {
  if (!values.length) return { labels: [], currentPoints: "", previousPoints: "", currentAreaPoints: "", previousAreaPoints: "" };
  const maximum = Math.max(1, ...values.flatMap((item) => [item.currentDays, item.previousDays]));
  const point = (value: number, index: number) => {
    const x = values.length === 1 ? 290 : 20 + index * (540 / (values.length - 1));
    const y = 170 - (value / maximum) * 120;
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  };
  const currentPoints = values.map((item, index) => point(item.currentDays, index)).join(" ");
  const previousPoints = values.map((item, index) => point(item.previousDays, index)).join(" ");
  return {
    labels: values.map((item) => item.label),
    currentPoints,
    previousPoints,
    currentAreaPoints: `${currentPoints} 560,175 20,175`,
    previousAreaPoints: `${previousPoints} 560,175 20,175`,
  };
}

function toMetrics(value: BackendMetrics): DashboardMetrics {
  const monthlyMaximum = Math.max(1, ...value.monthlyApplications.map((item) => item.count));
  const incompleteMaximum = Math.max(1, ...value.incompleteByStage.map((item) => item.count));
  const compliance = Math.round(Number(value.compliancePercent));
  const minimumCompliance = Math.round(Number(value.candidatesMeetingMinimumPercent));
  const minimumProfileCompletion = Number(value.minimumProfileCompletion);
  const averageProfileCompletion = Number(value.averageProfileCompletion);
  return {
    callId: String(value.callId),
    convocatoryTitle: value.callTitle,
    updatedAt: value.updatedAt,
    periodLabel: value.periodLabel,
    totalApplicants: Number(value.totalApplicants),
    averageProcessTimeLabel: value.totalApplicants ? formatDays(Number(value.averageProcessDays)) : "Sin datos",
    incompleteDocuments: Number(value.incompleteDocuments),
    complianceLabel: value.totalApplicants ? `${compliance}%` : "Sin datos",
    candidatesMeetingMinimum: Number(value.candidatesMeetingMinimum),
    minimumRequirementsLabel: value.totalApplicants ? `${minimumCompliance}%` : "Sin datos",
    minimumProfileCompletion,
    averageProfileCompletionLabel: value.totalApplicants
      ? `${averageProfileCompletion.toLocaleString("es-BO", { maximumFractionDigits: 1 })}%`
      : "Sin datos",
    stages: value.stages.map((stage) => ({
      stage: stage.stage,
      label: stage.label,
      count: Number(stage.count),
      conversionLabel: `${Math.round(Number(stage.conversionPercent))}%`,
      averageDaysLabel: formatDays(Number(stage.averageDays)),
      overdue: Number(stage.overdue),
      responsible: stage.responsible,
      visualPercent: Math.max(0, Math.min(100, Number(stage.conversionPercent))),
    })),
    incompleteItems: value.incompleteItems.map((item) => ({
      postulationId: String(item.postulationId),
      candidateName: item.candidateName,
      missing: item.missing,
    })),
    monthlyApplications: value.monthlyApplications.map((item) => ({
      label: item.label,
      valueLabel: String(item.count),
      visualPercent: item.count / monthlyMaximum * 100,
    })),
    stageTimeChart: toAreaChart(value.stageTimes),
    complianceChart: {
      completeLabel: "Completa",
      incompleteLabel: "Incompleta",
      completePercent: compliance,
      incompletePercent: value.totalApplicants ? 100 - compliance : 0,
      centerLabel: value.totalApplicants ? `${compliance}%` : "—",
    },
    minimumRequirementsChart: {
      completeLabel: "Cumplen",
      incompleteLabel: "No cumplen",
      completePercent: minimumCompliance,
      incompletePercent: value.totalApplicants ? 100 - minimumCompliance : 0,
      centerLabel: value.totalApplicants ? `${minimumCompliance}%` : "—",
    },
    incompleteByStage: value.incompleteByStage.map((item) => ({
      label: item.label,
      valueLabel: String(item.count),
      visualPercent: item.count / incompleteMaximum * 100,
    })),
  };
}

export function toDashboardResponse(value: BackendDashboardResponse): DashboardResponse {
  return {
    convocatories: value.convocatories.map((item) => ({ id: String(item.id), title: item.title })),
    metrics: value.metrics ? toMetrics(value.metrics) : null,
  };
}
