import { CandidateDocument } from "@/types";

export interface BackendCandidateDocument {
  id: number;
  candidateId: number;
  type: CandidateDocument["type"];
  name: string;
  contentType: string;
  fileSize: number;
  uploadDate: string;
}

export function toCandidateDocument(document: BackendCandidateDocument): CandidateDocument {
  return {
    ...document,
    id: String(document.id),
  };
}
