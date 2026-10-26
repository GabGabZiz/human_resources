// ─── User ────────────────────────────────────────────────────────────────────
export interface User {
  id: string;
  fullName: string;
  email: string;
  role: "admin" | "manager" | "viewer";
  avatarUrl?: string;
}

// ─── Auth ─────────────────────────────────────────────────────────────────────
export interface SignUpPayload {
  fullName: string;
  email: string;
  password: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface AuthResponse {
  user: User;
  token: string;
}

// ─── Candidate ────────────────────────────────────────────────────────────────
export interface Candidate {
  id: string;
  name: string;
  documentNumber: string;
  address: string;
  phone: string;
  email: string;
  availability: "immediate" | "15_days" | "30_days";
  skills: string[];
  education: CandidateEducation[];
  experience: CandidateExperience[];
  documents: CandidateDocument[];
  createdAt: string;
}

export interface CandidateEducation {
  id: string;
  degree: string;
  institution: string;
  year: number;
}

export interface CandidateExperience {
  id: string;
  role: string;
  organization: string;
  period: string;
}

export interface CandidateDocument {
  id: string;
  name: string;
  type: "cv" | "certificate" | "identity" | "other";
  uploadDate: string;
  status: "verified" | "pending" | "observed";
}

export interface CandidateDuplicateCase {
  id: string;
  candidateA: Candidate;
  candidateB: Candidate;
  score: number;
  reasons: string[];
  status: "pending" | "resolved";
  resolution?: "merged" | "linked" | "separate";
}

export interface CandidatesResponse {
  candidates: Candidate[];
  total: number;
}
// ─── Convocatory ─────────────────────────────────────────────────────────────
export type ConvocatoryStatus = "draft" | "open" | "closed";

export interface Convocatory {
  id: string;
  title: string;
  description: string;
  requirements: string;
  deadline: string; // ISO date string
  unit: string;
  status: ConvocatoryStatus;
  createdAt: string; // ISO date string
}

export interface ConvocatoriesResponse {
  convocatories: Convocatory[];
  total: number;
}

export interface ConvocatoryPayload {
  title: string;
  description: string;
  requirements: string;
  deadline: string;
  unit: string;
  status: ConvocatoryStatus;
}

// ─── Resume ───────────────────────────────────────────────────────────────────
export interface Resume {
  id: string;
  candidateName: string;
  fileName: string;
  uploadDate: string; // ISO date string
  status: "pending" | "reviewed" | "approved" | "rejected";
}

export interface ResumesResponse {
  resumes: Resume[];
  total: number;
}

// ─── Postulation ──────────────────────────────────────────────────────────────
export type PostulationStage =
  | "reception"
  | "review"
  | "evaluation"
  | "shortlist"
  | "decision";

export interface PostulationRequirement {
  id: string;
  label: string;
  status: "met" | "pending" | "missing";
  evidence?: string;
}

export interface PostulationEvent {
  id: string;
  type: "created" | "stage_change" | "comment" | "assignment" | "tag";
  title: string;
  description: string;
  author: string;
  timestamp: string;
  fromStage?: PostulationStage;
  toStage?: PostulationStage;
}

export interface Postulation {
  id: string;
  candidateName: string;
  convocatoryTitle: string;
  applicationDate: string; // ISO date string
  status: "pending" | "in_review" | "approved" | "rejected";
  stage: PostulationStage;
  assignedTo: string;
  tags: string[];
  requirements: PostulationRequirement[];
  timeline: PostulationEvent[];
}

export interface PostulationsResponse {
  postulations: Postulation[];
  total: number;
}

export interface PostulationPayload {
  candidateName: string;
  convocatoryTitle: string;
  applicationDate?: string;
  status?: Postulation["status"];
}

export interface PostulationImportRow {
  candidateName: string;
  convocatoryTitle: string;
  email?: string;
  documentNumber?: string;
}

// ─── Evaluation & Ranking ────────────────────────────────────────────────────
export interface EvaluationCriterion {
  id: string;
  label: string;
  description: string;
  weight: number;
}

export interface CandidateEvaluation {
  id: string;
  postulationId: string;
  candidateName: string;
  convocatoryTitle: string;
  scores: Record<string, number>;
  totalScore: number;
  rank?: number;
  comment: string;
  evaluator: string;
  status: "draft" | "completed";
  updatedAt: string;
}

export interface EvaluationsResponse {
  criteria: EvaluationCriterion[];
  evaluations: CandidateEvaluation[];
  total: number;
}

// ─── Log ──────────────────────────────────────────────────────────────────────
export interface Log {
  id: string;
  timestamp: string; // ISO date string
  user: string;
  action: string;
  module: string;
  status: "success" | "warning" | "error";
  entity?: string;
  entityId?: string;
  requestId?: string;
  ipMasked?: string;
  context?: string;
  before?: Record<string, unknown>;
  after?: Record<string, unknown>;
}

export interface LogsResponse {
  logs: Log[];
  total: number;
}

// ─── Access (Role Administration) ────────────────────────────────────────────
export interface Access {
  id: string;
  fullName: string;
  email: string;
  role: "admin" | "manager" | "viewer";
  active: boolean;
  lastAccess: string; // ISO date string
}

export interface AccessResponse {
  access: Access[];
  total: number;
}

export interface RoleDefinition {
  role: Access["role"];
  label: string;
  description: string;
  permissions: string[];
}

export interface RolePreview {
  currentRole: Access["role"];
  nextRole: Access["role"];
  gained: string[];
  lost: string[];
  retained: string[];
}

// ─── Settings ─────────────────────────────────────────────────────────────────
export interface SettingsData {
  companyName: string;
  defaultRole: "admin" | "manager" | "viewer";
  sessionTimeoutMinutes: number;
  allowSelfRegistration: boolean;
  emailNotifications: boolean;
  requireTwoFactor: boolean;
}

export interface SettingsResponse {
  settings: SettingsData;
}

// ─── Trio ─────────────────────────────────────────────────────────────────────
export interface TrioMember {
  evaluationId: string;
  postulationId: string;
  candidateName: string;
  totalScore: number;
  rank?: number;
}

export interface TrioObservation {
  id: string;
  author: string;
  text: string;
  createdAt: string;
}

export interface TrioEvent {
  id: string;
  title: string;
  description: string;
  author: string;
  timestamp: string;
}

export interface Trio {
  id: string;
  name: string;
  memberOne: string;
  memberTwo: string;
  memberThree: string;
  status: "active" | "inactive" | "draft" | "submitted" | "approved" | "observed";
  convocatoryTitle?: string;
  justification?: string;
  members?: TrioMember[];
  createdAt?: string;
  createdBy?: string;
  version?: number;
  observations?: TrioObservation[];
  timeline?: TrioEvent[];
}

export interface TriosResponse {
  trios: Trio[];
  total: number;
}

export interface TrioPayload {
  name: string;
  convocatoryTitle: string;
  justification: string;
  evaluationIds: string[];
  status: "draft" | "submitted";
  createdBy: string;
}

// ─── Dashboard ───────────────────────────────────────────────────────────────
export interface DashboardStageMetric {
  stage: PostulationStage;
  label: string;
  count: number;
  conversionLabel: string;
  averageDaysLabel: string;
  overdue: number;
  responsible: string;
  visualPercent: number;
}

export interface DashboardIncompleteDocument {
  postulationId: string;
  candidateName: string;
  missing: string[];
}

export interface DashboardBarPoint {
  label: string;
  valueLabel: string;
  visualPercent: number;
}

export interface DashboardAreaChart {
  labels: string[];
  currentPoints: string;
  previousPoints: string;
  currentAreaPoints: string;
  previousAreaPoints: string;
}

export interface DashboardComplianceChart {
  completeLabel: string;
  incompleteLabel: string;
  completePercent: number;
  incompletePercent: number;
  centerLabel: string;
}

export interface DashboardMetrics {
  convocatoryTitle: string;
  updatedAt: string;
  periodLabel: string;
  totalApplicants: number;
  averageProcessTimeLabel: string;
  incompleteDocuments: number;
  complianceLabel: string;
  stages: DashboardStageMetric[];
  incompleteItems: DashboardIncompleteDocument[];
  monthlyApplications: DashboardBarPoint[];
  stageTimeChart: DashboardAreaChart;
  complianceChart: DashboardComplianceChart;
  incompleteByStage: DashboardBarPoint[];
}

export interface DashboardResponse {
  convocatories: string[];
  metrics: DashboardMetrics | null;
}

// ─── Retention & Disposition ─────────────────────────────────────────────────
export type RetentionAction = "delete" | "anonymize";

export interface RetentionPolicy {
  id: string;
  name: string;
  documentType: string;
  baseDateField: string;
  retentionPeriodLabel: string;
  action: RetentionAction;
  status: "active" | "inactive";
  legalBasis: string;
  reviewedAt: string;
}

export interface DispositionCandidate {
  id: string;
  policyId: string;
  reference: string;
  holder: string;
  documentType: string;
  baseDate: string;
  dueDate: string;
  action: RetentionAction;
  status: "eligible" | "blocked" | "processed" | "failed";
  blockReason?: string;
}

export interface DispositionResultItem {
  candidateId: string;
  reference: string;
  outcome: "ready" | "processed" | "excluded" | "failed";
  message: string;
}

export interface DispositionBatch {
  id: string;
  createdAt: string;
  mode: "simulation" | "execution";
  requestedBy: string;
  total: number;
  succeeded: number;
  excluded: number;
  failed: number;
  certificateId: string;
  results: DispositionResultItem[];
}

export interface RetentionSummary {
  activePolicies: number;
  readyForDisposition: number;
  legallyBlocked: number;
  completedBatches: number;
}

export interface RetentionResponse {
  policies: RetentionPolicy[];
  candidates: DispositionCandidate[];
  batches: DispositionBatch[];
  summary: RetentionSummary;
  total: number;
}

export interface DispositionPreview {
  total: number;
  eligible: number;
  blocked: number;
  deleteCount: number;
  anonymizeCount: number;
  warnings: string[];
}

// ─── Upload ───────────────────────────────────────────────────────────────────
export interface UploadResponse {
  success: boolean;
  message: string;
}
