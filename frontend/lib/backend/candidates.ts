import { Candidate, CandidatesResponse } from "@/types";

export interface BackendCandidate {
  id: number;
  firstLastName: string;
  secondLastName: string | null;
  names: string;
  marriedLastName: string | null;
  documentType: string;
  documentNumber: string;
  documentIssuedIn: string | null;
  gender: string | null;
  maritalStatus: string | null;
  birthdate: string | null;
  birthPlace: string | null;
  nationality: string | null;
  address: string | null;
  zone: string | null;
  pensionFund: string | null;
  homeTelephone: string | null;
  cellphone: string | null;
  email: string | null;
  createdAt: string;
}

export interface BackendPage<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

function fullName(candidate: BackendCandidate): string {
  return [
    candidate.names,
    candidate.firstLastName,
    candidate.secondLastName,
    candidate.marriedLastName,
  ]
    .filter((part): part is string => Boolean(part?.trim()))
    .join(" ");
}

export function toFrontendCandidate(candidate: BackendCandidate): Candidate {
  return {
    id: String(candidate.id),
    name: fullName(candidate),
    documentNumber: candidate.documentNumber,
    address: candidate.address ?? "",
    phone: candidate.cellphone ?? candidate.homeTelephone ?? "",
    email: candidate.email ?? "",
    // These values belong to other backend resources and will be populated
    // when the candidate detail/resume integration is implemented.
    availability: "immediate",
    skills: [],
    education: [],
    experience: [],
    documents: [],
    createdAt: candidate.createdAt,
  };
}

export function toCandidatesResponse(
  page: BackendPage<BackendCandidate>,
): CandidatesResponse {
  return {
    candidates: page.content.map(toFrontendCandidate),
    total: page.totalElements,
  };
}
