import {
  Postulation,
  PostulationEvent,
  PostulationsResponse,
  PostulationStage,
  PostulationState,
  PostulationTag,
} from "@/types";
import { BackendPage } from "./candidates";

export interface BackendPostulation {
  id: number;
  resumeId: number;
  resumeVersion: number;
  candidateId: number;
  candidateName: string;
  callId: number;
  callTitle: string;
  receptionDate: string;
  registerDate: string;
  state: PostulationState;
  rulesScore: number | null;
  observations: string | null;
}

export interface BackendStateTransition {
  id: number;
  postulationId: number;
  stateFrom: PostulationState | null;
  stateTo: PostulationState;
  motive: string | null;
  transitionDate: string;
}

export interface BackendTag {
  id: number;
  name: string;
  description: string | null;
  colorHex: string;
}

export interface BackendPostulationTag {
  postulationId: number;
  tagId: number;
  name: string;
  description: string | null;
  colorHex: string;
  assignedAt: string;
}

export function stateToStage(state: PostulationState): PostulationStage {
  if (state === "received") return "reception";
  if (state === "in_review" || state === "observed") return "review";
  if (state === "preselected") return "evaluation";
  if (state === "in_trio") return "shortlist";
  return "decision";
}

function stateToStatus(state: PostulationState): Postulation["status"] {
  if (state === "received") return "pending";
  if (state === "approved") return "approved";
  if (state === "rejected" || state === "closed") return "rejected";
  return "in_review";
}

function toTag(value: BackendPostulationTag): PostulationTag {
  return {
    id: String(value.tagId),
    name: value.name,
    description: value.description ?? "",
    colorHex: value.colorHex,
    assignedAt: value.assignedAt,
  };
}

function toEvent(value: BackendStateTransition): PostulationEvent {
  const created = value.stateFrom === null;
  return {
    id: String(value.id),
    type: created ? "created" : "stage_change",
    title: created ? "Postulación registrada" : "Estado actualizado",
    description:
      value.motive?.trim() ||
      (created
        ? "Se registró la postulación."
        : `La postulación cambió a ${value.stateTo}.`),
    author: "Sistema",
    timestamp: value.transitionDate,
    fromStage: value.stateFrom ? stateToStage(value.stateFrom) : undefined,
    toStage: stateToStage(value.stateTo),
    fromState: value.stateFrom ?? undefined,
    toState: value.stateTo,
  };
}

export function toFrontendPostulation(
  value: BackendPostulation,
  transitions: BackendStateTransition[] = [],
  assignments: BackendPostulationTag[] = [],
): Postulation {
  const tagAssignments = assignments.map(toTag);
  return {
    id: String(value.id),
    resumeId: String(value.resumeId),
    resumeVersion: value.resumeVersion,
    candidateId: String(value.candidateId),
    candidateName: value.candidateName,
    callId: String(value.callId),
    convocatoryTitle: value.callTitle,
    applicationDate: value.receptionDate,
    status: stateToStatus(value.state),
    stage: stateToStage(value.state),
    state: value.state,
    rulesScore: value.rulesScore,
    observations: value.observations ?? "",
    assignedTo: "",
    tags: tagAssignments.map((tag) => tag.name),
    tagAssignments,
    requirements: [],
    timeline: [...transitions].reverse().map(toEvent),
  };
}

export function toPostulationsResponse(
  page: BackendPage<BackendPostulation>,
): PostulationsResponse {
  return {
    postulations: page.content.map((item) => toFrontendPostulation(item)),
    total: page.page.totalElements,
  };
}

export function toFrontendTag(value: BackendTag): PostulationTag {
  return {
    id: String(value.id),
    name: value.name,
    description: value.description ?? "",
    colorHex: value.colorHex,
  };
}
