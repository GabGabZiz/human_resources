import {
  Trio,
  TrioCandidatePreview,
  TrioCriterion,
  TrioCriterionResult,
  TrioProfileArea,
  AcademicLevel,
  CandidateAvailability,
  EducationType,
  CallRequirementResult,
} from "@/types";

export interface BackendTrioCriterion {
  id?: number;
  area: TrioProfileArea;
  label: string;
  weight: number;
}

export interface BackendTrioCriterionResult extends BackendTrioCriterion {
  completionPercentage: number;
  weightedScore: number;
}

export interface BackendTrioItem {
  id: number;
  trioId: number;
  postulationId: number;
  candidateId: number;
  candidateName: string;
  resumeId: number;
  postulationState: string;
  score: number;
  profileCompletionPercentage: number;
  requirementCompliancePercentage: number;
  mandatoryRequirementsMet: boolean;
  comment: string | null;
  criterionResults: BackendTrioCriterionResult[];
}

export interface BackendTrio {
  id: number;
  callId: number;
  callTitle: string;
  name: string;
  status: Trio["status"];
  createdBy: string | null;
  version: number;
  generationDate: string;
  comments: string | null;
  rankingConfigurationId: number | null;
  rankingConfigurationName: string | null;
  rankingConfigurationVersion: number | null;
  strengthThreshold: number;
  weaknessThreshold: number;
  minimumCompliancePercentage: number;
  memberCount: number;
  complete: boolean;
  criteria: BackendTrioCriterion[];
  items: BackendTrioItem[];
  observations: Array<{ id: number; author: string; text: string; createdAt: string }>;
}

export interface BackendTrioPreview {
  postulationId: number;
  candidateId: number;
  candidateName: string;
  resumeId: number;
  score: number;
  profileCompletionPercentage: number;
  requirementCompliancePercentage: number;
  mandatoryRequirementsMet: boolean;
  requirementResults: CallRequirementResult[];
  criterionResults: BackendTrioCriterionResult[];
  highestAcademicLevel: AcademicLevel | null;
  educationTypes: EducationType[];
  educationSummary: string;
  experienceYears: number;
  availability: CandidateAvailability;
  availableFrom: string | null;
}

function toCriterion(value: BackendTrioCriterion): TrioCriterion {
  return {
    id: value.id === undefined ? undefined : String(value.id),
    area: value.area,
    label: value.label,
    weight: Number(value.weight),
  };
}

function toCriterionResult(value: BackendTrioCriterionResult): TrioCriterionResult {
  return {
    ...toCriterion(value),
    completionPercentage: Number(value.completionPercentage),
    weightedScore: Number(value.weightedScore),
  };
}

export function toFrontendTrio(value: BackendTrio): Trio {
  const members = value.items.map((item, index) => ({
    evaluationId: String(item.id),
    postulationId: String(item.postulationId),
    candidateName: item.candidateName,
    totalScore: Number(item.score),
    profileCompletionPercentage: Number(item.profileCompletionPercentage),
    requirementCompliancePercentage: Number(item.requirementCompliancePercentage),
    mandatoryRequirementsMet: item.mandatoryRequirementsMet,
    rank: index + 1,
    criterionResults: item.criterionResults.map(toCriterionResult),
    justification: item.comment ?? "",
  }));
  return {
    id: String(value.id),
    name: value.name,
    memberOne: members[0]?.candidateName ?? "Pendiente de selección",
    memberTwo: members[1]?.candidateName ?? "Pendiente de selección",
    memberThree: members[2]?.candidateName ?? "Pendiente de selección",
    status: value.status,
    convocatoryTitle: value.callTitle,
    justification: value.comments ?? "",
    members,
    criteria: value.criteria.map(toCriterion),
    createdAt: value.generationDate,
    createdBy: value.createdBy ?? "Sistema",
    version: value.version,
    rankingConfigurationId: value.rankingConfigurationId === null ? undefined : String(value.rankingConfigurationId),
    rankingConfigurationName: value.rankingConfigurationName ?? undefined,
    rankingConfigurationVersion: value.rankingConfigurationVersion ?? undefined,
    strengthThreshold: Number(value.strengthThreshold),
    weaknessThreshold: Number(value.weaknessThreshold),
    minimumCompliancePercentage: Number(value.minimumCompliancePercentage),
    observations: value.observations.map((observation) => ({
      id: String(observation.id),
      author: observation.author,
      text: observation.text,
      createdAt: observation.createdAt,
    })),
    timeline: [{
      id: `trio-created-${value.id}`,
      title: value.status === "draft" ? "Borrador creado" : "Terna creada y enviada",
      description: `Se registró la versión ${value.version} de la terna.`,
      author: value.createdBy ?? "Sistema",
      timestamp: value.generationDate,
    }],
  };
}

export function toFrontendTrioPreview(value: BackendTrioPreview): TrioCandidatePreview {
  return {
    postulationId: String(value.postulationId),
    candidateId: String(value.candidateId),
    candidateName: value.candidateName,
    resumeId: String(value.resumeId),
    score: Number(value.score),
    profileCompletionPercentage: Number(value.profileCompletionPercentage),
    requirementCompliancePercentage: Number(value.requirementCompliancePercentage),
    mandatoryRequirementsMet: value.mandatoryRequirementsMet,
    requirementResults: value.requirementResults,
    criterionResults: value.criterionResults.map(toCriterionResult),
    highestAcademicLevel: value.highestAcademicLevel,
    educationTypes: value.educationTypes,
    educationSummary: value.educationSummary,
    experienceYears: Number(value.experienceYears),
    availability: value.availability ?? "not_specified",
    availableFrom: value.availableFrom ?? undefined,
  };
}
