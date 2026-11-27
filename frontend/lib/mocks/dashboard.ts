import { DashboardMetrics, DashboardResponse } from "@/types";

const EMPTY_AREA = { labels: [], currentPoints: "", previousPoints: "", currentAreaPoints: "", previousAreaPoints: "" };

const DASHBOARD_METRICS: DashboardMetrics[] = [
  {
    callId: "mock-frontend",
    convocatoryTitle: "Convocatoria para Desarrollador Frontend",
    updatedAt: "2026-10-25T16:30:00.000Z",
    periodLabel: "Últimos 90 días",
    totalApplicants: 34,
    averageProcessTimeLabel: "18 días",
    incompleteDocuments: 7,
    complianceLabel: "79%",
    candidatesMeetingMinimum: 19,
    minimumRequirementsLabel: "56%",
    minimumProfileCompletion: 70,
    averageProfileCompletionLabel: "68,4%",
    stages: [
      { stage: "reception", label: "Entradas", count: 34, conversionLabel: "100%", averageDaysLabel: "1,2 días", overdue: 2, responsible: "Mesa de entrada", visualPercent: 100 },
      { stage: "review", label: "Revisión", count: 25, conversionLabel: "74%", averageDaysLabel: "3,5 días", overdue: 4, responsible: "Ana Belén Vargas", visualPercent: 74 },
      { stage: "preselection", label: "Preselección", count: 14, conversionLabel: "56%", averageDaysLabel: "6,1 días", overdue: 3, responsible: "Analista de RR. HH.", visualPercent: 56 },
      { stage: "trio", label: "Terna", count: 6, conversionLabel: "43%", averageDaysLabel: "4,0 días", overdue: 1, responsible: "Coordinación RR. HH.", visualPercent: 43 },
      { stage: "decision", label: "Decisión", count: 2, conversionLabel: "33%", averageDaysLabel: "3,2 días", overdue: 0, responsible: "Dirección", visualPercent: 24 },
    ],
    incompleteItems: [
      { postulationId: "post-003", candidateName: "Juan Carlos López Martínez", missing: ["Título profesional", "Certificado de experiencia"] },
      { postulationId: "post-006", candidateName: "Alicia Fernanda Mendoza", missing: ["Documento de identidad actualizado"] },
      { postulationId: "post-007", candidateName: "Diego Andrés Salvatierra", missing: ["Certificado de experiencia"] },
    ],
    monthlyApplications: [
      { label: "May", valueLabel: "3", visualPercent: 30 }, { label: "Jun", valueLabel: "5", visualPercent: 50 }, { label: "Jul", valueLabel: "4", visualPercent: 40 }, { label: "Ago", valueLabel: "8", visualPercent: 80 }, { label: "Sep", valueLabel: "6", visualPercent: 60 }, { label: "Oct", valueLabel: "10", visualPercent: 100 },
    ],
    stageTimeChart: { labels: ["Recepción", "Revisión", "Evaluación", "Terna", "Decisión"], currentPoints: "20,145 155,118 290,55 425,86 560,105", previousPoints: "20,155 155,132 290,82 425,102 560,120", currentAreaPoints: "20,145 155,118 290,55 425,86 560,105 560,175 20,175", previousAreaPoints: "20,155 155,132 290,82 425,102 560,120 560,175 20,175" },
    complianceChart: { completeLabel: "Completa", incompleteLabel: "Incompleta", completePercent: 79, incompletePercent: 21, centerLabel: "79%" },
    minimumRequirementsChart: { completeLabel: "Cumplen", incompleteLabel: "No cumplen", completePercent: 56, incompletePercent: 44, centerLabel: "56%" },
    incompleteByStage: [{ label: "Recepción", valueLabel: "2", visualPercent: 29 }, { label: "Revisión", valueLabel: "4", visualPercent: 57 }, { label: "Evaluación", valueLabel: "1", visualPercent: 14 }, { label: "Terna", valueLabel: "0", visualPercent: 0 }],
  },
  {
    callId: "mock-data",
    convocatoryTitle: "Convocatoria para Analista de Datos",
    updatedAt: "2026-10-25T16:30:00.000Z",
    periodLabel: "Últimos 90 días",
    totalApplicants: 21,
    averageProcessTimeLabel: "14 días",
    incompleteDocuments: 3,
    complianceLabel: "86%",
    candidatesMeetingMinimum: 15,
    minimumRequirementsLabel: "71%",
    minimumProfileCompletion: 70,
    averageProfileCompletionLabel: "74,2%",
    stages: [
      { stage: "reception", label: "Entradas", count: 21, conversionLabel: "100%", averageDaysLabel: "0,8 días", overdue: 1, responsible: "Mesa de entrada", visualPercent: 100 },
      { stage: "review", label: "Revisión", count: 17, conversionLabel: "81%", averageDaysLabel: "2,4 días", overdue: 2, responsible: "Marco Antonio Rojas", visualPercent: 81 },
      { stage: "preselection", label: "Preselección", count: 9, conversionLabel: "53%", averageDaysLabel: "5,2 días", overdue: 1, responsible: "Analista de RR. HH.", visualPercent: 53 },
      { stage: "trio", label: "Terna", count: 3, conversionLabel: "33%", averageDaysLabel: "3,1 días", overdue: 0, responsible: "Coordinación RR. HH.", visualPercent: 33 },
      { stage: "decision", label: "Decisión", count: 1, conversionLabel: "33%", averageDaysLabel: "2,5 días", overdue: 0, responsible: "Dirección", visualPercent: 18 },
    ],
    incompleteItems: [{ postulationId: "post-005", candidateName: "Carlos Roberto Díaz Ruiz", missing: ["Certificado de experiencia"] }],
    monthlyApplications: [{ label: "May", valueLabel: "2", visualPercent: 25 }, { label: "Jun", valueLabel: "4", visualPercent: 50 }, { label: "Jul", valueLabel: "3", visualPercent: 38 }, { label: "Ago", valueLabel: "6", visualPercent: 75 }, { label: "Sep", valueLabel: "5", visualPercent: 63 }, { label: "Oct", valueLabel: "8", visualPercent: 100 }],
    stageTimeChart: { labels: ["Recepción", "Revisión", "Evaluación", "Terna", "Decisión"], currentPoints: "20,150 155,128 290,72 425,100 560,118", previousPoints: "20,160 155,142 290,92 425,112 560,130", currentAreaPoints: "20,150 155,128 290,72 425,100 560,118 560,175 20,175", previousAreaPoints: "20,160 155,142 290,92 425,112 560,130 560,175 20,175" },
    complianceChart: { completeLabel: "Completa", incompleteLabel: "Incompleta", completePercent: 86, incompletePercent: 14, centerLabel: "86%" },
    minimumRequirementsChart: { completeLabel: "Cumplen", incompleteLabel: "No cumplen", completePercent: 71, incompletePercent: 29, centerLabel: "71%" },
    incompleteByStage: [{ label: "Recepción", valueLabel: "1", visualPercent: 33 }, { label: "Revisión", valueLabel: "1", visualPercent: 33 }, { label: "Evaluación", valueLabel: "1", visualPercent: 33 }, { label: "Terna", valueLabel: "0", visualPercent: 0 }],
  },
  {
    callId: "mock-projects",
    convocatoryTitle: "Convocatoria para Gerente de Proyectos",
    updatedAt: "2026-10-25T16:30:00.000Z",
    periodLabel: "Últimos 90 días",
    totalApplicants: 0,
    averageProcessTimeLabel: "Sin datos",
    incompleteDocuments: 0,
    complianceLabel: "Sin datos",
    candidatesMeetingMinimum: 0,
    minimumRequirementsLabel: "Sin datos",
    minimumProfileCompletion: 70,
    averageProfileCompletionLabel: "Sin datos",
    stages: [],
    incompleteItems: [],
    monthlyApplications: [],
    stageTimeChart: EMPTY_AREA,
    complianceChart: { completeLabel: "Completa", incompleteLabel: "Incompleta", completePercent: 0, incompletePercent: 0, centerLabel: "—" },
    minimumRequirementsChart: { completeLabel: "Cumplen", incompleteLabel: "No cumplen", completePercent: 0, incompletePercent: 0, centerLabel: "—" },
    incompleteByStage: [],
  },
];

export function mockGetDashboard(convocatoryTitle?: string, period = "90"): DashboardResponse {
  const selected = DASHBOARD_METRICS.find((item) => item.convocatoryTitle === convocatoryTitle) ?? DASHBOARD_METRICS[0];
  const periodLabel = period === "30" ? "Últimos 30 días" : period === "all" ? "Todo el proceso" : "Últimos 90 días";
  return {
    convocatories: DASHBOARD_METRICS.map((item) => ({ id: item.callId, title: item.convocatoryTitle })),
    metrics: selected ? { ...selected, periodLabel } : null,
  };
}
