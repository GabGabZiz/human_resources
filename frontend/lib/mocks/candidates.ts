import {
  Candidate,
  CandidateDocument,
  CandidateDuplicateCase,
  CandidatesResponse,
  UploadResponse,
} from "@/types";

// Seeded candidate list — mirrors the mockup table rows
export const MOCK_CANDIDATES: Candidate[] = [
  {
    id: "cand-001",
    name: "Emilia Celia Prado Nuñez",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "hello@buzzusborne.com",
    availability: "immediate",
    skills: ["React", "TypeScript", "Diseño de interfaces"],
    education: [{ id: "edu-001", degree: "Ingeniería de Sistemas", institution: "Universidad Católica Boliviana", year: 2022 }],
    experience: [{ id: "exp-001", role: "Desarrolladora Frontend", organization: "Andes Digital", period: "2022 - Actualidad" }],
    documents: [{ id: "doc-001", name: "CV_Emilia_Prado.pdf", type: "ucb_resume", uploadDate: "2026-09-15" }],
    createdAt: "2026-09-15T10:30:00.000Z",
  },
  {
    id: "cand-002",
    name: "Gabriela Zulema Britta Zizold Sem.",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "buzzgraphics@gmail.com",
    availability: "fifteen_days",
    skills: ["Python", "SQL", "Análisis de datos"],
    education: [{ id: "edu-002", degree: "Ingeniería Industrial", institution: "Universidad Mayor de San Andrés", year: 2020 }],
    experience: [{ id: "exp-002", role: "Analista de datos", organization: "Data Bolivia", period: "2021 - Actualidad" }],
    documents: [{ id: "doc-002", name: "CV_Gabriela_Zizold.pdf", type: "ucb_resume", uploadDate: "2026-09-18" }],
    createdAt: "2026-09-18T08:20:00.000Z",
  },
  {
    id: "cand-003",
    name: "Gabriela Z. Zizold",
    documentNumber: "9180622",
    address: "C. México #1790",
    phone: "77778199",
    email: "jina@coolapps.com",
    availability: "fifteen_days",
    skills: ["Python", "SQL"],
    education: [{ id: "edu-003", degree: "Ingeniería Industrial", institution: "UMSA", year: 2020 }],
    experience: [{ id: "exp-003", role: "Analista", organization: "Data Bolivia", period: "2021 - 2025" }],
    documents: [{ id: "doc-003", name: "Hoja_de_vida_G_Zizold.pdf", type: "ucb_resume", uploadDate: "2026-09-20" }],
    createdAt: "2026-09-20T13:40:00.000Z",
  },
  {
    id: "cand-004",
    name: "Juan Carlos López Martínez",
    documentNumber: "6754123",
    address: "Av. Arce #2200",
    phone: "71234567",
    email: "juan.lopez@email.com",
    availability: "thirty_days",
    skills: ["Gestión de proyectos", "Scrum", "Liderazgo"],
    education: [{ id: "edu-004", degree: "Administración de Empresas", institution: "Universidad Católica Boliviana", year: 2018 }],
    experience: [{ id: "exp-004", role: "Jefe de proyectos", organization: "Consultora Sur", period: "2019 - Actualidad" }],
    documents: [{ id: "doc-004", name: "CV_Juan_Lopez.pdf", type: "ucb_resume", uploadDate: "2026-10-01" }],
    createdAt: "2026-10-01T11:15:00.000Z",
  },
];

const DUPLICATE_CASES: Array<{
  id: string;
  candidateAId: string;
  candidateBId: string;
  score: number;
  reasons: string[];
  status: "pending" | "resolved";
  resolution?: "merged" | "linked" | "separate";
}> = [
  {
    id: "dup-001",
    candidateAId: "cand-002",
    candidateBId: "cand-003",
    score: 92,
    reasons: ["Mismo número de documento", "Nombre muy similar", "Formación coincidente"],
    status: "pending",
  },
];

export function mockGetCandidates(): CandidatesResponse {
  return {
    candidates: MOCK_CANDIDATES,
    total: MOCK_CANDIDATES.length,
  };
}

export function mockGetCandidate(id: string): Candidate | undefined {
  return MOCK_CANDIDATES.find((candidate) => candidate.id === id);
}

export function mockUpdateCandidate(
  id: string,
  updates: Partial<Pick<Candidate, "name" | "documentNumber" | "address" | "phone" | "email" | "availability" | "skills">>,
): Candidate | undefined {
  const index = MOCK_CANDIDATES.findIndex((candidate) => candidate.id === id);
  if (index === -1) return undefined;
  MOCK_CANDIDATES[index] = { ...MOCK_CANDIDATES[index], ...updates };
  return MOCK_CANDIDATES[index];
}

export function mockAddCandidateDocument(
  candidateId: string,
  document: Pick<CandidateDocument, "name" | "type">,
): CandidateDocument | undefined {
  const candidate = mockGetCandidate(candidateId);
  if (!candidate) return undefined;
  const created: CandidateDocument = {
    id: `doc-${Date.now()}`,
    ...document,
    uploadDate: new Date().toISOString(),
  };
  candidate.documents.unshift(created);
  return created;
}

export function mockGetDuplicateCases(): CandidateDuplicateCase[] {
  return DUPLICATE_CASES.flatMap((item) => {
    const candidateA = mockGetCandidate(item.candidateAId);
    const candidateB = mockGetCandidate(item.candidateBId);
    if (!candidateA || !candidateB) return [];
    const duplicate: CandidateDuplicateCase = {
      id: item.id,
      candidateA,
      candidateB,
      score: item.score,
      reasons: item.reasons,
      status: item.status,
      detectedAt: new Date().toISOString(),
    };
    if (item.resolution) duplicate.resolution = item.resolution;
    return [duplicate];
  });
}

export function mockResolveDuplicate(
  id: string,
  resolution: "merged" | "linked" | "separate",
  primaryCandidateId?: string,
): CandidateDuplicateCase | undefined {
  const item = DUPLICATE_CASES.find((duplicate) => duplicate.id === id);
  if (!item) return undefined;
  const candidateA = mockGetCandidate(item.candidateAId);
  const candidateB = mockGetCandidate(item.candidateBId);
  if (!candidateA || !candidateB) return undefined;
  item.status = "resolved";
  item.resolution = resolution;

  if (resolution === "merged" && primaryCandidateId) {
    const secondaryId =
      item.candidateAId === primaryCandidateId
        ? item.candidateBId
        : item.candidateAId;
    const primary = mockGetCandidate(primaryCandidateId);
    const secondary = mockGetCandidate(secondaryId);
    if (primary && secondary) {
      primary.skills = Array.from(new Set([...primary.skills, ...secondary.skills]));
      primary.education = [...primary.education, ...secondary.education];
      primary.experience = [...primary.experience, ...secondary.experience];
      primary.documents = [...primary.documents, ...secondary.documents];
      const secondaryIndex = MOCK_CANDIDATES.findIndex(
        (candidate) => candidate.id === secondaryId,
      );
      if (secondaryIndex >= 0) MOCK_CANDIDATES.splice(secondaryIndex, 1);
    }
  }
  return {
    id: item.id,
    candidateA,
    candidateB,
    score: item.score,
    reasons: item.reasons,
    status: item.status,
    resolution,
    detectedAt: new Date().toISOString(),
    resolvedAt: new Date().toISOString(),
  };
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  void _file;
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
