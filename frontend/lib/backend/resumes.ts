import { CandidateResume } from "@/types";

export interface BackendResume {
  id: number;
  candidateId: number;
  candidateName: string;
  version: number;
  date: string;
  place: string | null;
  comment: string | null;
  fileName: string | null;
  contentType: string | null;
  fileSize: number | null;
  contentHash: string | null;
  hasFile: boolean;
  extractionStatus?: "not_processed" | "processed" | "partial";
  extractedRecords?: number;
  extractionWarnings?: string | null;
  createdAt: string;
}

export function toCandidateResume(resume: BackendResume): CandidateResume {
  return {
    id: String(resume.id),
    candidateId: String(resume.candidateId),
    candidateName: resume.candidateName,
    version: resume.version,
    date: resume.date,
    place: resume.place ?? "",
    comment: resume.comment ?? "",
    fileName: resume.fileName ?? "",
    contentType: resume.contentType ?? "",
    fileSize: resume.fileSize,
    contentHash: resume.contentHash ?? "",
    hasFile: resume.hasFile,
    extractionStatus: resume.extractionStatus ?? "not_processed",
    extractedRecords: resume.extractedRecords ?? 0,
    extractionWarnings: resume.extractionWarnings ?? "",
    createdAt: resume.createdAt,
  };
}
