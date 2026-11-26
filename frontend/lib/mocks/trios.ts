import { CandidateEvaluation, Trio, TrioObservation, TrioPayload, TriosResponse, UploadResponse } from "@/types";
import { MOCK_EVALUATIONS } from "./evaluations";

// Seeded trios list — mirrors a table of grouped members
export const MOCK_TRIOS: Trio[] = [
  {
    id: "trio-001",
    name: "Terna Frontend 2026",
    memberOne: "Emilia Celia Prado Nuñez",
    memberTwo: "Alicia Fernanda Mendoza",
    memberThree: "Diego Andrés Salvatierra",
    status: "submitted",
    convocatoryTitle: "Convocatoria para Desarrollador Frontend",
    justification: "Se seleccionaron tres perfiles que cumplen los requisitos documentales y cuentan con evaluaciones completadas.",
    members: [memberFromEvaluation("eval-001"), memberFromEvaluation("eval-006"), memberFromEvaluation("eval-007")],
    createdAt: "2026-10-24T15:30:00.000Z",
    createdBy: "Ana Belén Vargas",
    version: 1,
    observations: [{ id: "obs-001", author: "Lucía Fernández", text: "Revisar disponibilidad de incorporación antes de emitir la decisión.", createdAt: "2026-10-25T10:20:00.000Z" }],
    timeline: [
      { id: "trio-event-002", title: "Enviada a revisión", description: "La terna fue remitida al comité.", author: "Ana Belén Vargas", timestamp: "2026-10-24T16:00:00.000Z" },
      { id: "trio-event-001", title: "Terna creada", description: "Se registró la versión 1 de la terna.", author: "Ana Belén Vargas", timestamp: "2026-10-24T15:30:00.000Z" },
    ],
  },
  {
    id: "trio-002",
    name: "Terna Analítica preliminar",
    memberOne: "Gabriela Zulema Britta Zizold Sem.",
    memberTwo: "Carlos Roberto Díaz Ruiz",
    memberThree: "Pendiente de selección",
    status: "draft",
    convocatoryTitle: "Convocatoria para Analista de Datos",
    justification: "Borrador pendiente de un tercer candidato elegible.",
    members: [memberFromEvaluation("eval-002"), memberFromEvaluation("eval-005")],
    createdAt: "2026-10-25T09:10:00.000Z",
    createdBy: "Marco Antonio Rojas",
    version: 1,
    observations: [],
    timeline: [{ id: "trio-event-003", title: "Borrador creado", description: "La terna permanece incompleta.", author: "Marco Antonio Rojas", timestamp: "2026-10-25T09:10:00.000Z" }],
  },
];

function memberFromEvaluation(id: string) {
  const evaluation = MOCK_EVALUATIONS.find((item) => item.id === id);
  if (!evaluation) throw new Error(`Evaluación mock ${id} no encontrada.`);
  return {
    evaluationId: evaluation.id,
    postulationId: evaluation.postulationId,
    candidateName: evaluation.candidateName,
    totalScore: evaluation.totalScore,
    profileCompletionPercentage: evaluation.completionPercentage ?? 75,
    requirementCompliancePercentage: 80,
    mandatoryRequirementsMet: true,
    rank: evaluation.rank,
    justification: "Perfil seleccionado por su evaluación y adecuación a la convocatoria.",
  };
}

export function mockGetTrios(): TriosResponse {
  return {
    trios: MOCK_TRIOS,
    total: MOCK_TRIOS.length,
  };
}

export function mockGetTrio(id: string) {
  return MOCK_TRIOS.find((item) => item.id === id);
}

export function mockGetEligibleCandidates(convocatoryTitle?: string): CandidateEvaluation[] {
  return MOCK_EVALUATIONS.filter((item) => item.status === "completed" && (!convocatoryTitle || item.convocatoryTitle === convocatoryTitle));
}

export function mockCreateTrio(payload: TrioPayload): Trio {
  const members = (payload.evaluationIds ?? []).map(memberFromEvaluation);
  const trio: Trio = {
    id: `trio-${Date.now()}`,
    name: payload.name,
    memberOne: members[0]?.candidateName ?? "",
    memberTwo: members[1]?.candidateName ?? "",
    memberThree: members[2]?.candidateName ?? "",
    status: payload.status,
    convocatoryTitle: payload.convocatoryTitle,
    justification: payload.members.map((member) => member.justification).join("\n\n"),
    members,
    createdAt: new Date().toISOString(),
    createdBy: payload.createdBy,
    version: 1,
    observations: [],
    timeline: [{ id: `trio-event-${Date.now()}`, title: payload.status === "submitted" ? "Terna creada y enviada" : "Borrador creado", description: payload.status === "submitted" ? "La terna fue remitida a revisión." : "La terna fue guardada como borrador.", author: payload.createdBy, timestamp: new Date().toISOString() }],
  };
  MOCK_TRIOS.unshift(trio);
  return trio;
}

export function mockUpdateTrio(id: string, updates: Partial<Pick<Trio, "name" | "justification" | "status">>) {
  const trio = mockGetTrio(id);
  if (!trio) return undefined;
  if (updates.status && updates.status !== trio.status) {
    trio.timeline = [{ id: `trio-event-${Date.now()}`, title: updates.status === "submitted" ? "Enviada a revisión" : "Estado actualizado", description: `La terna cambió al estado ${updates.status}.`, author: "Usuario", timestamp: new Date().toISOString() }, ...(trio.timeline ?? [])];
  }
  Object.assign(trio, updates);
  return trio;
}

export function mockAddTrioObservation(id: string, author: string, text: string): TrioObservation | undefined {
  const trio = mockGetTrio(id);
  if (!trio) return undefined;
  const observation: TrioObservation = { id: `obs-${Date.now()}`, author, text, createdAt: new Date().toISOString() };
  trio.observations = [observation, ...(trio.observations ?? [])];
  trio.timeline = [{ id: `trio-event-${Date.now()}`, title: "Observación registrada", description: text, author, timestamp: observation.createdAt }, ...(trio.timeline ?? [])];
  return observation;
}

export function mockReviewTrio(id: string, decision: "approved" | "observed", author: string, comment: string) {
  const trio = mockGetTrio(id);
  if (!trio) return undefined;
  if (trio.status !== "submitted") throw new Error("Sólo una terna en revisión puede recibir una decisión.");
  trio.status = decision;
  if (comment.trim()) {
    const observation: TrioObservation = { id: `obs-${Date.now()}`, author, text: comment.trim(), createdAt: new Date().toISOString() };
    trio.observations = [observation, ...(trio.observations ?? [])];
  }
  trio.timeline = [{ id: `trio-event-${Date.now()}`, title: decision === "approved" ? "Terna aprobada" : "Terna observada", description: comment.trim() || (decision === "approved" ? "El comité aprobó la terna." : "El comité solicitó ajustes."), author, timestamp: new Date().toISOString() }, ...(trio.timeline ?? [])];
  return trio;
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
