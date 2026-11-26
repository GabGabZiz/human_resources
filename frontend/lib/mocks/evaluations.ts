import { CandidateEvaluation, EvaluationCriterion, EvaluationsResponse } from "@/types";

export const EVALUATION_CRITERIA: EvaluationCriterion[] = [
  { id: "experience", label: "Experiencia", description: "Trayectoria relevante para el cargo.", weight: 30 },
  { id: "education", label: "Formación", description: "Estudios y certificaciones requeridas.", weight: 25 },
  { id: "technical", label: "Competencias técnicas", description: "Dominio de conocimientos y herramientas del puesto.", weight: 30 },
  { id: "interview", label: "Entrevista", description: "Comunicación, motivación y ajuste institucional.", weight: 15 },
];

export const MOCK_EVALUATIONS: CandidateEvaluation[] = [
  { id: "eval-001", postulationId: "post-001", candidateName: "Emilia Celia Prado Nuñez", convocatoryTitle: "Convocatoria para Desarrollador Frontend", scores: { experience: 86, education: 90, technical: 92, interview: 80 }, totalScore: 87.9, requirementCompliancePercentage: 100, mandatoryRequirementsMet: true, rank: 1, comment: "Sólido dominio técnico y buen portafolio.", evaluator: "Ana Belén Vargas", status: "completed", updatedAt: "2026-10-22T14:30:00.000Z" },
  { id: "eval-002", postulationId: "post-002", candidateName: "Gabriela Zulema Britta Zizold Sem.", convocatoryTitle: "Convocatoria para Analista de Datos", scores: { experience: 88, education: 85, technical: 91, interview: 90 }, totalScore: 88.5, requirementCompliancePercentage: 88, mandatoryRequirementsMet: true, rank: 1, comment: "Perfil consistente para análisis avanzado.", evaluator: "Marco Antonio Rojas", status: "completed", updatedAt: "2026-10-22T14:30:00.000Z" },
  { id: "eval-005", postulationId: "post-005", candidateName: "Carlos Roberto Díaz Ruiz", convocatoryTitle: "Convocatoria para Analista de Datos", scores: { experience: 80, education: 84, technical: 86, interview: 75 }, totalScore: 82.1, requirementCompliancePercentage: 63, mandatoryRequirementsMet: false, rank: 2, comment: "Buen nivel técnico; validar disponibilidad.", evaluator: "Marco Antonio Rojas", status: "completed", updatedAt: "2026-10-22T14:30:00.000Z" },
  { id: "eval-003", postulationId: "post-003", candidateName: "Juan Carlos López Martínez", convocatoryTitle: "Convocatoria para Desarrollador Frontend", scores: { experience: 62, education: 72, technical: 58, interview: 70 }, totalScore: 64.5, requirementCompliancePercentage: 50, mandatoryRequirementsMet: false, comment: "Pendiente profundizar conocimientos técnicos.", evaluator: "Ana Belén Vargas", status: "draft", updatedAt: "2026-10-22T14:30:00.000Z" },
  { id: "eval-004", postulationId: "post-004", candidateName: "María Elena García Flores", convocatoryTitle: "Convocatoria para Gerente de Proyectos", scores: { experience: 90, education: 82, technical: 78, interview: 88 }, totalScore: 84.1, requirementCompliancePercentage: 100, mandatoryRequirementsMet: true, rank: 1, comment: "Experiencia amplia liderando equipos.", evaluator: "Lucía Fernández", status: "completed", updatedAt: "2026-10-22T14:30:00.000Z" },
  { id: "eval-006", postulationId: "post-006", candidateName: "Alicia Fernanda Mendoza", convocatoryTitle: "Convocatoria para Desarrollador Frontend", scores: { experience: 82, education: 84, technical: 86, interview: 79 }, totalScore: 83.4, requirementCompliancePercentage: 80, mandatoryRequirementsMet: true, rank: 2, comment: "Experiencia relevante en aplicaciones institucionales.", evaluator: "Ana Belén Vargas", status: "completed", updatedAt: "2026-10-23T10:15:00.000Z" },
  { id: "eval-007", postulationId: "post-007", candidateName: "Diego Andrés Salvatierra", convocatoryTitle: "Convocatoria para Desarrollador Frontend", scores: { experience: 78, education: 80, technical: 82, interview: 77 }, totalScore: 79.8, requirementCompliancePercentage: 75, mandatoryRequirementsMet: false, rank: 3, comment: "Buen potencial y experiencia con React.", evaluator: "Ana Belén Vargas", status: "completed", updatedAt: "2026-10-23T11:20:00.000Z" },
];

export function mockGetEvaluations(convocatoryTitle?: string): EvaluationsResponse {
  const evaluations = convocatoryTitle ? MOCK_EVALUATIONS.filter((item) => item.convocatoryTitle === convocatoryTitle) : MOCK_EVALUATIONS;
  return { criteria: EVALUATION_CRITERIA, evaluations, total: evaluations.length };
}

export function mockGetEvaluation(id: string) {
  return MOCK_EVALUATIONS.find((item) => item.id === id);
}

export function mockUpdateEvaluation(
  id: string,
  updates: Partial<Pick<CandidateEvaluation, "scores" | "comment" | "evaluator" | "status">>,
) {
  const item = mockGetEvaluation(id);
  if (!item) return undefined;
  Object.assign(item, updates);
  item.updatedAt = new Date().toISOString();
  return item;
}
