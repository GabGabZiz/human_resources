import {
  Candidate,
  CandidatesResponse,
  CandidateUpdatePayload,
  CandidateAvailability,
} from "@/types";
import { formatDateForApi } from "@/lib/dates";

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
  availability: CandidateAvailability;
  availableFrom: string | null;
  createdAt: string;
  active?: boolean;
  mergedIntoCandidateId?: number | null;
}

export interface BackendPage<T> {
  content: T[];
  page: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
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
    availability: candidate.availability ?? "not_specified",
    availableFrom: candidate.availableFrom ?? undefined,
    skills: [],
    education: [],
    experience: [],
    documents: [],
    createdAt: candidate.createdAt,
    active: candidate.active ?? true,
    mergedIntoCandidateId: candidate.mergedIntoCandidateId == null
      ? undefined
      : String(candidate.mergedIntoCandidateId),
    personalData: {
      firstLastName: candidate.firstLastName,
      secondLastName: candidate.secondLastName ?? "",
      names: candidate.names,
      marriedLastName: candidate.marriedLastName ?? "",
      documentType: candidate.documentType,
      documentIssuedIn: candidate.documentIssuedIn ?? "",
      gender: candidate.gender ?? "",
      maritalStatus: candidate.maritalStatus ?? "",
      birthdate: candidate.birthdate ?? "",
      birthPlace: candidate.birthPlace ?? "",
      nationality: candidate.nationality ?? "",
      zone: candidate.zone ?? "",
      pensionFund: candidate.pensionFund ?? "",
      homeTelephone: candidate.homeTelephone ?? "",
      cellphone: candidate.cellphone ?? "",
    },
  };
}

export function toCandidatesResponse(
  page: BackendPage<BackendCandidate>,
): CandidatesResponse {
  return {
    candidates: page.content.map(toFrontendCandidate),
    total: page.page.totalElements,
  };
}

export function toBackendCandidatePayload(
  payload: CandidateUpdatePayload,
): Omit<CandidateUpdatePayload, "availableFrom"> & { availableFrom: string | null } {
  return {
    ...payload,
    birthdate: formatDateForApi(payload.birthdate),
    availableFrom: payload.availableFrom ? formatDateForApi(payload.availableFrom) : null,
  };
}
