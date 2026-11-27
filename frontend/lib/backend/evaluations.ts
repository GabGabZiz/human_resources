import { CandidateEvaluation, EvaluationCriterion, EvaluationsResponse } from "@/types";

export interface BackendEvaluationCriterion {
  id: string;
  label: string;
  description: string;
  weight: number;
}

export interface BackendCandidateEvaluation {
  id: number;
  postulationId: number;
  callId: number;
  candidateName: string;
  callTitle: string;
  scores: Record<string, number>;
  totalScore: number;
  completionPercentage: number;
  requirementCompliancePercentage: number;
  mandatoryRequirementsMet: boolean;
  rank: number | null;
  comment: string;
  evaluator: string;
  status: "draft" | "completed";
  updatedAt: string;
}

export interface BackendEvaluationsResponse {
  criteria: BackendEvaluationCriterion[];
  evaluations: BackendCandidateEvaluation[];
  total: number;
}

function toCriterion(value: BackendEvaluationCriterion): EvaluationCriterion {
  return {
    id: value.id,
    label: value.label,
    description: value.description,
    weight: Number(value.weight),
  };
}

export function toCandidateEvaluation(value: BackendCandidateEvaluation): CandidateEvaluation {
  return {
    id: String(value.id),
    postulationId: String(value.postulationId),
    callId: String(value.callId),
    candidateName: value.candidateName,
    convocatoryTitle: value.callTitle,
    scores: Object.fromEntries(
      Object.entries(value.scores).map(([criterion, score]) => [criterion, Number(score)]),
    ),
    totalScore: Number(value.totalScore),
    completionPercentage: Number(value.completionPercentage),
    requirementCompliancePercentage: Number(value.requirementCompliancePercentage),
    mandatoryRequirementsMet: value.mandatoryRequirementsMet,
    rank: value.rank ?? undefined,
    comment: value.comment ?? "",
    evaluator: value.evaluator ?? "",
    status: value.status,
    updatedAt: value.updatedAt,
  };
}

export function toEvaluationsResponse(value: BackendEvaluationsResponse): EvaluationsResponse {
  return {
    criteria: value.criteria.map(toCriterion),
    evaluations: value.evaluations.map(toCandidateEvaluation),
    total: value.total,
  };
}
