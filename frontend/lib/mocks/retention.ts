import {
  DispositionBatch,
  DispositionCandidate,
  DispositionPreview,
  DispositionResultItem,
  RetentionPolicy,
  RetentionResponse,
} from "@/types";

export const MOCK_RETENTION_POLICIES: RetentionPolicy[] = [
  {
    id: "policy-001",
    name: "Postulaciones no seleccionadas",
    documentType: "CV y documentos de respaldo",
    baseDateField: "Cierre de la convocatoria",
    retentionPeriodLabel: "24 meses",
    action: "delete",
    status: "active",
    legalBasis: "Política institucional de archivo de selección",
    reviewedAt: "2026-09-30T14:00:00.000Z",
  },
  {
    id: "policy-002",
    name: "Expedientes de personal seleccionado",
    documentType: "Expediente de contratación",
    baseDateField: "Fecha de conclusión laboral",
    retentionPeriodLabel: "5 años",
    action: "anonymize",
    status: "active",
    legalBasis: "Política de protección de datos personales",
    reviewedAt: "2026-09-30T14:10:00.000Z",
  },
  {
    id: "policy-003",
    name: "Evidencia técnica temporal",
    documentType: "Archivos de importación y OCR",
    baseDateField: "Fecha de procesamiento",
    retentionPeriodLabel: "12 meses",
    action: "delete",
    status: "active",
    legalBasis: "Procedimiento operativo de gestión documental",
    reviewedAt: "2026-10-03T16:30:00.000Z",
  },
];

const MOCK_DISPOSITION_CANDIDATES: DispositionCandidate[] = [
  {
    id: "ret-item-001",
    policyId: "policy-001",
    reference: "EXP-2023-0184",
    holder: "María G. P***",
    documentType: "CV y respaldos",
    baseDate: "2024-07-18",
    dueDate: "2026-07-18",
    action: "delete",
    status: "eligible",
  },
  {
    id: "ret-item-002",
    policyId: "policy-001",
    reference: "EXP-2023-0219",
    holder: "Carlos A. R***",
    documentType: "CV y respaldos",
    baseDate: "2024-08-02",
    dueDate: "2026-08-02",
    action: "delete",
    status: "blocked",
    blockReason: "Postulación vinculada a un proceso de revisión activo.",
  },
  {
    id: "ret-item-003",
    policyId: "policy-002",
    reference: "PER-2019-0041",
    holder: "Ana S. M***",
    documentType: "Expediente de contratación",
    baseDate: "2021-09-30",
    dueDate: "2026-09-30",
    action: "anonymize",
    status: "eligible",
  },
  {
    id: "ret-item-004",
    policyId: "policy-002",
    reference: "PER-2019-0057",
    holder: "José L. V***",
    documentType: "Expediente de contratación",
    baseDate: "2021-10-10",
    dueDate: "2026-10-10",
    action: "anonymize",
    status: "blocked",
    blockReason: "Bloqueo legal vigente hasta nueva instrucción.",
  },
  {
    id: "ret-item-005",
    policyId: "policy-003",
    reference: "OCR-2025-0098",
    holder: "Lote de importación 0098",
    documentType: "Archivos temporales de OCR",
    baseDate: "2025-10-12",
    dueDate: "2026-10-12",
    action: "delete",
    status: "eligible",
  },
  {
    id: "ret-item-006",
    policyId: "policy-003",
    reference: "IMP-2025-0144",
    holder: "Lote de importación 0144",
    documentType: "Archivo temporal de importación",
    baseDate: "2025-10-20",
    dueDate: "2026-10-20",
    action: "delete",
    status: "eligible",
  },
];

const MOCK_DISPOSITION_BATCHES: DispositionBatch[] = [
  {
    id: "batch-2026-009",
    createdAt: "2026-09-15T15:20:00.000Z",
    mode: "execution",
    requestedBy: "Gabriela Z. Zizold",
    total: 12,
    succeeded: 10,
    excluded: 2,
    failed: 0,
    certificateId: "ACT-2026-009",
    results: [],
  },
  {
    id: "batch-2026-008",
    createdAt: "2026-08-28T13:05:00.000Z",
    mode: "simulation",
    requestedBy: "Gabriela Z. Zizold",
    total: 8,
    succeeded: 7,
    excluded: 1,
    failed: 0,
    certificateId: "SIM-2026-008",
    results: [],
  },
];

export interface RetentionFilters {
  search?: string;
  policyId?: string;
  status?: DispositionCandidate["status"];
}

export function mockGetRetention(filters: RetentionFilters = {}): RetentionResponse {
  const term = filters.search?.trim().toLocaleLowerCase("es") ?? "";
  const candidates = MOCK_DISPOSITION_CANDIDATES.filter((candidate) => {
    const matchesTerm = !term || [candidate.reference, candidate.holder, candidate.documentType].some((value) => value.toLocaleLowerCase("es").includes(term));
    const matchesPolicy = !filters.policyId || candidate.policyId === filters.policyId;
    const matchesStatus = !filters.status || candidate.status === filters.status;
    return matchesTerm && matchesPolicy && matchesStatus;
  });
  return {
    policies: MOCK_RETENTION_POLICIES,
    candidates,
    batches: MOCK_DISPOSITION_BATCHES,
    summary: {
      activePolicies: MOCK_RETENTION_POLICIES.filter((policy) => policy.status === "active").length,
      readyForDisposition: MOCK_DISPOSITION_CANDIDATES.filter((candidate) => candidate.status === "eligible").length,
      legallyBlocked: MOCK_DISPOSITION_CANDIDATES.filter((candidate) => candidate.status === "blocked").length,
      completedBatches: MOCK_DISPOSITION_BATCHES.filter((batch) => batch.mode === "execution").length,
    },
    total: candidates.length,
  };
}

export function mockPreviewDisposition(candidateIds: string[]): DispositionPreview {
  const selected = selectCandidates(candidateIds);
  const eligible = selected.filter((candidate) => candidate.status === "eligible");
  const blocked = selected.filter((candidate) => candidate.status === "blocked");
  return {
    total: selected.length,
    eligible: eligible.length,
    blocked: blocked.length,
    deleteCount: eligible.filter((candidate) => candidate.action === "delete").length,
    anonymizeCount: eligible.filter((candidate) => candidate.action === "anonymize").length,
    warnings: blocked.map((candidate) => `${candidate.reference}: ${candidate.blockReason ?? "Expediente bloqueado."}`),
  };
}

export function mockRunDisposition(candidateIds: string[], mode: DispositionBatch["mode"], requestedBy: string) {
  const selected = selectCandidates(candidateIds);
  const results: DispositionResultItem[] = selected.map((candidate) => {
    if (candidate.status === "blocked") return { candidateId: candidate.id, reference: candidate.reference, outcome: "excluded", message: candidate.blockReason ?? "Expediente excluido por bloqueo." };
    if (candidate.status !== "eligible") return { candidateId: candidate.id, reference: candidate.reference, outcome: "excluded", message: "El expediente ya no está disponible para disposición." };
    if (mode === "simulation") return { candidateId: candidate.id, reference: candidate.reference, outcome: "ready", message: candidate.action === "delete" ? "Listo para eliminación." : "Listo para anonimización." };
    if (candidate.id === "ret-item-005") {
      candidate.status = "failed";
      return { candidateId: candidate.id, reference: candidate.reference, outcome: "failed", message: "No fue posible verificar la integridad del archivo origen." };
    }
    candidate.status = "processed";
    return { candidateId: candidate.id, reference: candidate.reference, outcome: "processed", message: candidate.action === "delete" ? "Eliminación aplicada y evidencia mínima conservada." : "Datos personales anonimizados." };
  });
  const batchNumber = String(MOCK_DISPOSITION_BATCHES.length + 10).padStart(3, "0");
  const batch: DispositionBatch = {
    id: `batch-2026-${batchNumber}`,
    createdAt: new Date().toISOString(),
    mode,
    requestedBy,
    total: results.length,
    succeeded: results.filter((result) => result.outcome === "processed" || result.outcome === "ready").length,
    excluded: results.filter((result) => result.outcome === "excluded").length,
    failed: results.filter((result) => result.outcome === "failed").length,
    certificateId: `${mode === "simulation" ? "SIM" : "ACT"}-2026-${batchNumber}`,
    results,
  };
  MOCK_DISPOSITION_BATCHES.unshift(batch);
  return batch;
}

export function mockGetDispositionBatch(id: string) {
  return MOCK_DISPOSITION_BATCHES.find((batch) => batch.id === id);
}

function selectCandidates(candidateIds: string[]) {
  const uniqueIds = new Set(candidateIds);
  return MOCK_DISPOSITION_CANDIDATES.filter((candidate) => uniqueIds.has(candidate.id));
}
