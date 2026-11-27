import {
  Postulation,
  PostulationEvent,
  PostulationRequirement,
  PostulationStage,
  PostulationsResponse,
  UploadResponse,
} from "@/types";

interface MockPostulationPayload {
  candidateName: string;
  convocatoryTitle: string;
  applicationDate?: string;
  status?: Postulation["status"];
}

const DEFAULT_REQUIREMENTS: Array<Pick<PostulationRequirement, "label" | "status" | "evidence">> = [
  { label: "Currículum actualizado", status: "met", evidence: "CV_postulante.pdf" },
  { label: "Documento de identidad", status: "met", evidence: "Documento_identidad.pdf" },
  { label: "Título profesional", status: "pending" },
  { label: "Certificados de experiencia", status: "missing" },
];

function requirements(overrides: Partial<Record<number, PostulationRequirement["status"]>> = {}) {
  return DEFAULT_REQUIREMENTS.map((item, index) => ({
    id: `req-${index + 1}`,
    ...item,
    status: overrides[index] ?? item.status,
  }));
}

function initialTimeline(
  candidateName: string,
  applicationDate: string,
  stage: PostulationStage,
  assignedTo: string,
): PostulationEvent[] {
  const events: PostulationEvent[] = [{
    id: `event-created-${candidateName}`,
    type: "created",
    title: "Postulación registrada",
    description: `Se registró la postulación de ${candidateName}.`,
    author: "Sistema",
    timestamp: `${applicationDate}T09:00:00.000Z`,
    toStage: "reception",
  }];
  if (stage !== "reception") {
    events.unshift({
      id: `event-stage-${candidateName}`,
      type: "stage_change",
      title: "Etapa actualizada",
      description: `La postulación avanzó a ${stageLabel(stage)}.`,
      author: assignedTo || "Equipo de selección",
      timestamp: `${applicationDate}T15:30:00.000Z`,
      fromStage: "reception",
      toStage: stage,
    });
  }
  return events;
}

function seededPostulation(data: Pick<Postulation, "id" | "candidateName" | "convocatoryTitle" | "applicationDate" | "status" | "stage" | "assignedTo" | "tags"> & { requirementOverrides?: Partial<Record<number, PostulationRequirement["status"]>> }): Postulation {
  return {
    ...data,
    resumeId: `mock-resume-${data.id}`,
    resumeVersion: 1,
    candidateId: `mock-candidate-${data.id}`,
    callId: `mock-call-${data.id}`,
    state: data.stage === "reception" ? "received" : data.stage === "review" ? "in_review" : data.stage === "evaluation" ? "preselected" : data.stage === "shortlist" ? "in_trio" : data.status === "rejected" ? "rejected" : "approved",
    rulesScore: null,
    observations: "",
    tagAssignments: data.tags.map((name, index) => ({ id: `mock-tag-${index}`, name, description: "", colorHex: "#6D28D9" })),
    requirements: requirements(data.requirementOverrides),
    timeline: initialTimeline(data.candidateName, data.applicationDate, data.stage, data.assignedTo),
  };
}

export const MOCK_POSTULATIONS: Postulation[] = [
  seededPostulation({ id: "post-001", candidateName: "Emilia Celia Prado Nuñez", convocatoryTitle: "Convocatoria para Desarrollador Frontend", applicationDate: "2024-08-15", status: "in_review", stage: "review", assignedTo: "Ana Belén Vargas", tags: ["Perfil completo", "Frontend"] }),
  seededPostulation({ id: "post-002", candidateName: "Gabriela Zulema Britta Zizold Sem.", convocatoryTitle: "Convocatoria para Analista de Datos", applicationDate: "2024-08-18", status: "approved", stage: "decision", assignedTo: "Marco Antonio Rojas", tags: ["Prioridad alta"], requirementOverrides: { 2: "met", 3: "met" } }),
  seededPostulation({ id: "post-003", candidateName: "Juan Carlos López Martínez", convocatoryTitle: "Convocatoria para Desarrollador Frontend", applicationDate: "2024-08-20", status: "pending", stage: "reception", assignedTo: "", tags: ["Nuevo"] }),
  seededPostulation({ id: "post-004", candidateName: "María Elena García Flores", convocatoryTitle: "Convocatoria para Gerente de Proyectos", applicationDate: "2024-08-22", status: "rejected", stage: "decision", assignedTo: "Ana Belén Vargas", tags: ["No elegible"] }),
  seededPostulation({ id: "post-005", candidateName: "Carlos Roberto Díaz Ruiz", convocatoryTitle: "Convocatoria para Analista de Datos", applicationDate: "2024-08-25", status: "in_review", stage: "evaluation", assignedTo: "Marco Antonio Rojas", tags: ["Datos"] }),
];

export function mockGetPostulations(): PostulationsResponse {
  return {
    postulations: MOCK_POSTULATIONS,
    total: MOCK_POSTULATIONS.length,
  };
}

export function mockCreatePostulation(
  payload: MockPostulationPayload,
): Postulation {
  const applicationDate = payload.applicationDate ?? new Date().toISOString();
  const postulation: Postulation = {
    id: `post-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    resumeId: `mock-resume-${Date.now()}`,
    resumeVersion: 1,
    candidateId: `mock-candidate-${Date.now()}`,
    candidateName: payload.candidateName,
    callId: `mock-call-${Date.now()}`,
    convocatoryTitle: payload.convocatoryTitle,
    applicationDate,
    status: payload.status ?? "pending",
    stage: "reception",
    state: "received",
    rulesScore: null,
    observations: "",
    assignedTo: "",
    tags: ["Nuevo"],
    tagAssignments: [{ id: "mock-tag-new", name: "Nuevo", description: "", colorHex: "#6D28D9" }],
    requirements: requirements(),
    timeline: initialTimeline(payload.candidateName, applicationDate.slice(0, 10), "reception", ""),
  };
  MOCK_POSTULATIONS.unshift(postulation);
  return postulation;
}

export function mockGetPostulation(id: string): Postulation | undefined {
  return MOCK_POSTULATIONS.find((item) => item.id === id);
}

export function mockUpdatePostulation(
  id: string,
  updates: Partial<Pick<Postulation, "assignedTo" | "tags" | "requirements" | "status">>,
  author = "Usuario",
): Postulation | undefined {
  const postulation = mockGetPostulation(id);
  if (!postulation) return undefined;
  if (updates.assignedTo !== undefined && updates.assignedTo !== postulation.assignedTo) {
    postulation.timeline.unshift(createEvent("assignment", "Responsable actualizado", updates.assignedTo ? `${updates.assignedTo} quedó a cargo de la postulación.` : "La postulación quedó sin responsable.", author));
  }
  if (updates.tags !== undefined && updates.tags.join("|") !== postulation.tags.join("|")) {
    postulation.timeline.unshift(createEvent("tag", "Etiquetas actualizadas", updates.tags.length ? updates.tags.join(", ") : "Se retiraron todas las etiquetas.", author));
  }
  Object.assign(postulation, updates);
  return postulation;
}

const ALLOWED_TRANSITIONS: Record<PostulationStage, PostulationStage[]> = {
  reception: ["review"],
  review: ["reception", "evaluation"],
  evaluation: ["review", "shortlist"],
  shortlist: ["evaluation", "decision"],
  decision: ["shortlist"],
};

export function mockTransitionPostulation(id: string, toStage: PostulationStage, author: string, comment?: string): Postulation | undefined {
  const postulation = mockGetPostulation(id);
  if (!postulation) return undefined;
  if (!ALLOWED_TRANSITIONS[postulation.stage].includes(toStage)) {
    throw new Error(`No se puede pasar de ${stageLabel(postulation.stage)} a ${stageLabel(toStage)}.`);
  }
  const fromStage = postulation.stage;
  postulation.stage = toStage;
  postulation.state = toStage === "reception" ? "received" : toStage === "review" ? "in_review" : toStage === "evaluation" ? "preselected" : toStage === "shortlist" ? "in_trio" : "approved";
  postulation.status = toStage === "reception" ? "pending" : toStage === "decision" ? "approved" : "in_review";
  postulation.timeline.unshift({
    ...createEvent("stage_change", "Etapa actualizada", comment?.trim() || `La postulación avanzó a ${stageLabel(toStage)}.`, author),
    fromStage,
    toStage,
  });
  return postulation;
}

export function mockAddPostulationComment(id: string, author: string, comment: string): Postulation | undefined {
  const postulation = mockGetPostulation(id);
  if (!postulation) return undefined;
  postulation.timeline.unshift(createEvent("comment", "Comentario agregado", comment, author));
  return postulation;
}

function createEvent(type: PostulationEvent["type"], title: string, description: string, author: string): PostulationEvent {
  return { id: `event-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`, type, title, description, author, timestamp: new Date().toISOString() };
}

export function stageLabel(stage: PostulationStage) {
  return { reception: "Recepción", review: "Revisión", evaluation: "Evaluación", shortlist: "Preselección", decision: "Decisión" }[stage];
}

export function allowedTransitions(stage: PostulationStage) {
  return ALLOWED_TRANSITIONS[stage];
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
