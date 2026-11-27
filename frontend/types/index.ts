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
  availability: CandidateAvailability;
  availableFrom?: string;
  skills: string[];
  education: CandidateEducation[];
  experience: CandidateExperience[];
  documents: CandidateDocument[];
  createdAt: string;
  active?: boolean;
  mergedIntoCandidateId?: string;
  personalData?: CandidatePersonalData;
}

export interface CandidatePersonalData {
  firstLastName: string;
  secondLastName: string;
  names: string;
  marriedLastName: string;
  documentType: string;
  documentIssuedIn: string;
  gender: string;
  maritalStatus: string;
  birthdate: string;
  birthPlace: string;
  nationality: string;
  zone: string;
  pensionFund: string;
  homeTelephone: string;
  cellphone: string;
}

export interface CandidateUpdatePayload extends CandidatePersonalData {
  documentNumber: string;
  address: string;
  email: string;
  availability: CandidateAvailability;
  availableFrom: string;
}

export type CandidateAvailability = "immediate" | "fifteen_days" | "thirty_days" | "not_specified";
export type AcademicLevel = "secondary" | "technical_middle" | "technical_higher" | "bachelor" | "master" | "doctorate";
export type EducationType = "formal_degree" | "diploma" | "specialization" | "course" | "certification" | "seminar" | "other";
export type AcademicClassificationStatus = "inferred" | "confirmed" | "pending_review";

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
  type:
    | "ucb_resume"
    | "subject_plan"
    | "academic_support"
    | "professional_support"
    | "teaching_support"
    | "identity_copy";
  uploadDate: string;
  contentType?: string;
  fileSize?: number;
}

export interface CandidateDuplicateCase {
  id: string;
  candidateA: Candidate;
  candidateB: Candidate;
  score: number;
  reasons: string[];
  status: "pending" | "resolved";
  resolution?: "merged" | "linked" | "separate";
  primaryCandidateId?: string;
  detectedAt: string;
  resolvedAt?: string;
  resolvedBy?: string;
}

export interface CandidatesResponse {
  candidates: Candidate[];
  total: number;
}
// ─── Convocatory ─────────────────────────────────────────────────────────────
export type ConvocatoryStatus = "draft" | "open" | "closed";
export type AcademicRequirementType = "undergraduate" | "postgraduate";
export type CallDocumentCode =
  | "ucb_resume"
  | "subject_plan"
  | "academic_support"
  | "professional_support"
  | "teaching_support"
  | "identity_copy";

export interface ConvocatoryAcademicRequirement {
  id?: string;
  type: AcademicRequirementType;
  description: string;
  required: boolean;
  sortOrder: number;
}

export interface ConvocatoryDocumentRequirement {
  id?: string;
  code: CallDocumentCode;
  label: string;
  required: boolean;
  formatVersion: string;
  sortOrder: number;
}

export interface AcademicDepartmentOption {
  id: string;
  code: string;
  name: string;
}

export interface AcademicSubjectOption {
  id: string;
  departmentId: string;
  code: string;
  name: string;
}

export interface Convocatory {
  id: string;
  title: string;
  description: string;
  requirements: string;
  publicationDate: string; // ISO LocalDate
  deadline: string; // ISO date string
  unit: string;
  status: ConvocatoryStatus;
  callCode: string;
  subjectCode: string;
  subjectName: string;
  minimumProfessionalExperienceMonths: number;
  minimumTeachingExperienceMonths: number;
  higherEducationDiplomaRequired: boolean;
  cvFormatVersion: string;
  subjectPlanFormatVersion: string;
  academicRequirements: ConvocatoryAcademicRequirement[];
  documentRequirements: ConvocatoryDocumentRequirement[];
  departmentId: string;
  subjectId: string;
}

export interface ConvocatoriesResponse {
  convocatories: Convocatory[];
  total: number;
}

export interface ConvocatoryPayload {
  title: string;
  description: string;
  requirements: string;
  publicationDate: string;
  deadline: string;
  unit: string;
  status: ConvocatoryStatus;
  callCode: string;
  subjectCode: string;
  subjectName: string;
  minimumProfessionalExperienceMonths: number;
  minimumTeachingExperienceMonths: number;
  higherEducationDiplomaRequired: boolean;
  cvFormatVersion: string;
  subjectPlanFormatVersion: string;
  academicRequirements: ConvocatoryAcademicRequirement[];
  documentRequirements: ConvocatoryDocumentRequirement[];
  departmentId: string;
  subjectId: string;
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

export interface CandidateResume {
  id: string;
  candidateId: string;
  candidateName: string;
  version: number;
  date: string;
  place: string;
  comment: string;
  fileName: string;
  contentType: string;
  fileSize: number | null;
  contentHash: string;
  hasFile: boolean;
  extractionStatus: "not_processed" | "processed" | "partial";
  extractedRecords: number;
  extractionWarnings: string;
  createdAt: string;
}

export interface CandidateResumesResponse {
  resumes: CandidateResume[];
  total: number;
}

export interface CandidateResumePayload {
  date: string;
  place: string;
  comment: string;
}

export interface AcademicGrade {
  id: string;
  resumeId: string;
  title: string;
  institution: string;
  grade: string;
  graduationDate: string;
  academicLevel: AcademicLevel | null;
  educationType: EducationType;
  classificationStatus: AcademicClassificationStatus;
  classificationConfidence: number;
}

export interface AcademicGradePayload {
  title: string;
  institution: string;
  grade: string;
  graduationDate: string;
  academicLevel?: AcademicLevel | null;
  educationType?: EducationType;
}

export interface LanguageSkill {
  id: string;
  resumeId: string;
  languageName: string;
  readingLevel: string;
  writingLevel: string;
  speakingLevel: string;
}

export interface LanguageSkillPayload {
  languageName: string;
  readingLevel: string;
  writingLevel: string;
  speakingLevel: string;
}

export interface CurrentJob {
  id: string;
  resumeId: string;
  employerName: string;
  positionTitle: string;
  officeTelephone: string;
  officeAddress: string;
  incorporationDate: string;
}

export interface CurrentJobPayload {
  employerName: string;
  positionTitle: string;
  officeTelephone: string;
  officeAddress: string;
  incorporationDate: string;
}

export interface ProfessionalExperience {
  id: string;
  resumeId: string;
  professionalStartDate: string | null;
  workPlace: string;
  positionTitle: string;
  startDate: string;
  endDate: string | null;
}

export interface ProfessionalExperiencePayload {
  professionalStartDate: string;
  workPlace: string;
  positionTitle: string;
  startDate: string;
  endDate: string;
}

export interface TeachingExperience {
  id: string;
  resumeId: string;
  teachingStartDate: string | null;
  ucbTeachingStartDate: string | null;
  subject: string;
  university: string;
  startDate: string;
  endDate: string | null;
}

export interface TeachingExperiencePayload {
  teachingStartDate: string;
  ucbTeachingStartDate: string;
  subject: string;
  university: string;
  startDate: string;
  endDate: string;
}

export interface CourseTaught {
  id: string;
  resumeId: string;
  title: string;
  institution: string;
  city: string;
  country: string;
}

export interface CourseTaughtPayload {
  title: string;
  institution: string;
  city: string;
  country: string;
}

export interface CatalogOption {
  id: string;
  title: string;
}

export interface Publication {
  id: string;
  resumeId: string;
  publicationTypeId: string;
  publicationType: string;
  title: string;
  publicationPlace: string;
  publicationDate: string;
}

export interface PublicationPayload {
  publicationTypeId: string;
  title: string;
  publicationPlace: string;
  publicationDate: string;
}

export interface Distinction {
  id: string;
  resumeId: string;
  distinctionClassId: string;
  distinctionClass: string;
  distinctionTypeId: string;
  distinctionType: string;
  organization: string;
  place: string;
  distinctionDate: string;
}

export interface DistinctionPayload {
  distinctionClassId: string;
  distinctionTypeId: string;
  organization: string;
  place: string;
  distinctionDate: string;
}

export interface Affiliation {
  id: string;
  resumeId: string;
  institution: string;
  condition: string;
  date: string;
}

export interface AffiliationPayload {
  institution: string;
  condition: string;
  date: string;
}

export interface WorkReference {
  id: string;
  resumeId: string;
  fullName: string;
  positionTitle: string;
  institution: string;
  employmentRelationship: string;
  phone: string;
  email: string;
}

export interface WorkReferencePayload {
  fullName: string;
  positionTitle: string;
  institution: string;
  employmentRelationship: string;
  phone: string;
  email: string;
}

export interface RelativeDeclaration {
  id: string;
  resumeId: string;
  fullName: string;
  positionTitle: string;
  entryYear: number | null;
}

export interface RelativeDeclarationPayload {
  fullName: string;
  positionTitle: string;
  entryYear: string;
}

export interface AuditActivity {
  id: string;
  resumeId: string;
  auditTypeId: string;
  auditType: string;
  title: string;
  contractingOrganization: string;
  activityDate: string;
}

export interface AuditActivityPayload {
  auditTypeId: string;
  title: string;
  contractingOrganization: string;
  activityDate: string;
}

// ─── Postulation ──────────────────────────────────────────────────────────────
export type PostulationStage =
  | "reception"
  | "review"
  | "evaluation"
  | "shortlist"
  | "decision";

export type DashboardFunnelStage =
  | "reception"
  | "review"
  | "preselection"
  | "trio"
  | "decision";

export type PostulationState =
  | "received"
  | "in_review"
  | "observed"
  | "preselected"
  | "in_trio"
  | "approved"
  | "rejected"
  | "closed";

export interface PostulationTag {
  id: string;
  name: string;
  description: string;
  colorHex: string;
  assignedAt?: string;
}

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
  fromState?: PostulationState;
  toState?: PostulationState;
}

export interface Postulation {
  id: string;
  resumeId: string;
  resumeVersion: number;
  candidateId: string;
  candidateName: string;
  callId: string;
  convocatoryTitle: string;
  applicationDate: string; // ISO date string
  status: "pending" | "in_review" | "approved" | "rejected";
  stage: PostulationStage;
  state: PostulationState;
  rulesScore: number | null;
  observations: string;
  assignedTo: string;
  tags: string[];
  tagAssignments: PostulationTag[];
  requirements: PostulationRequirement[];
  timeline: PostulationEvent[];
}

export interface PostulationsResponse {
  postulations: Postulation[];
  total: number;
}

export interface PostulationPayload {
  callId: string;
  resumeId: string;
  receptionDate: string;
  observations?: string;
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
  callId?: string;
  candidateName: string;
  convocatoryTitle: string;
  scores: Record<string, number>;
  totalScore: number;
  completionPercentage?: number;
  requirementCompliancePercentage: number;
  mandatoryRequirementsMet: boolean;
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
export type TrioProfileArea =
  | "personal_data"
  | "academic_formation"
  | "professional_experience"
  | "languages"
  | "courses_and_distinctions"
  | "references"
  | "documents"
  | "evaluation_score";

export interface TrioCriterion {
  id?: string;
  area: TrioProfileArea;
  label: string;
  weight: number;
}

export interface RankingConfiguration {
  id: string;
  name: string;
  version: number;
  description?: string;
  active: boolean;
  createdBy: string;
  createdAt: string;
  supersedesId?: string;
  strengthThreshold: number;
  weaknessThreshold: number;
  minimumCompliancePercentage: number;
  criteria: TrioCriterion[];
}

export interface RankingConfigurationsResponse {
  configurations: RankingConfiguration[];
  total: number;
}

export interface TrioCriterionResult extends TrioCriterion {
  completionPercentage: number;
  weightedScore: number;
}

export interface TrioMember {
  evaluationId: string;
  postulationId: string;
  candidateName: string;
  totalScore: number;
  profileCompletionPercentage: number;
  requirementCompliancePercentage: number;
  mandatoryRequirementsMet: boolean;
  rank?: number;
  criterionResults?: TrioCriterionResult[];
  justification: string;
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
  criteria?: TrioCriterion[];
  rankingConfigurationId?: string;
  rankingConfigurationName?: string;
  rankingConfigurationVersion?: number;
  strengthThreshold?: number;
  weaknessThreshold?: number;
  minimumCompliancePercentage?: number;
}

export interface TrioAreaSummary {
  area: TrioProfileArea;
  label: string;
  averagePercentage: number;
}

export interface TrioMemberSummary {
  postulationId: string;
  candidateName: string;
  compliance: number;
  meetsMinimum: boolean;
  strongestArea?: TrioAreaSummary;
  weakestArea?: TrioAreaSummary;
}

export interface TrioSummary {
  trioId: string;
  memberCount: number;
  averageCompliance: number;
  highestCompliance: number;
  lowestCompliance: number;
  compliantMembers: number;
  minimumCompliancePercentage: number;
  strengthThreshold: number;
  weaknessThreshold: number;
  strengths: TrioAreaSummary[];
  acceptableAreas: TrioAreaSummary[];
  weaknesses: TrioAreaSummary[];
  members: TrioMemberSummary[];
  narrative: string;
}

export interface TriosResponse {
  trios: Trio[];
  total: number;
}

export interface TrioPayload {
  callId: string;
  rankingConfigurationId?: string;
  name: string;
  members: Array<{
    postulationId: string;
    justification: string;
  }>;
  criteria?: Array<Pick<TrioCriterion, "area" | "weight">>;
  status: "draft" | "submitted";
  createdBy: string;
  convocatoryTitle?: string;
  evaluationIds?: string[];
}

export interface TrioCandidatePreview {
  postulationId: string;
  candidateId: string;
  candidateName: string;
  resumeId: string;
  score: number;
  profileCompletionPercentage: number;
  requirementCompliancePercentage: number;
  mandatoryRequirementsMet: boolean;
  requirementResults: CallRequirementResult[];
  criterionResults: TrioCriterionResult[];
  highestAcademicLevel: AcademicLevel | null;
  educationTypes: EducationType[];
  educationSummary: string;
  experienceYears: number;
  availability: CandidateAvailability;
  availableFrom?: string;
}

export interface CallRequirementResult {
  code: string;
  label: string;
  required: boolean;
  met: boolean;
  evidence: string;
}

// ─── Dashboard ───────────────────────────────────────────────────────────────
export interface DashboardStageMetric {
  stage: DashboardFunnelStage;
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
  callId: string;
  convocatoryTitle: string;
  updatedAt: string;
  periodLabel: string;
  totalApplicants: number;
  averageProcessTimeLabel: string;
  incompleteDocuments: number;
  complianceLabel: string;
  candidatesMeetingMinimum: number;
  minimumRequirementsLabel: string;
  minimumProfileCompletion: number;
  averageProfileCompletionLabel: string;
  stages: DashboardStageMetric[];
  incompleteItems: DashboardIncompleteDocument[];
  monthlyApplications: DashboardBarPoint[];
  stageTimeChart: DashboardAreaChart;
  complianceChart: DashboardComplianceChart;
  minimumRequirementsChart: DashboardComplianceChart;
  incompleteByStage: DashboardBarPoint[];
}

export interface DashboardResponse {
  convocatories: DashboardCallOption[];
  metrics: DashboardMetrics | null;
}

export interface DashboardCallOption {
  id: string;
  title: string;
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
