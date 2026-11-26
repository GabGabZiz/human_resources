import { BackendCandidate, toFrontendCandidate } from "@/lib/backend/candidates";
import { CandidateDuplicateCase } from "@/types";

export interface BackendCandidateDuplicateCase {
  id: number;
  candidateA: BackendCandidate;
  candidateB: BackendCandidate;
  score: number;
  reasons: string[];
  status: "pending" | "resolved";
  resolution: "merged" | "linked" | "separate" | null;
  primaryCandidateId: number | null;
  detectedAt: string;
  resolvedAt: string | null;
  resolvedBy: string | null;
}

export function toCandidateDuplicateCase(
  duplicate: BackendCandidateDuplicateCase,
): CandidateDuplicateCase {
  return {
    id: String(duplicate.id),
    candidateA: toFrontendCandidate(duplicate.candidateA),
    candidateB: toFrontendCandidate(duplicate.candidateB),
    score: duplicate.score,
    reasons: duplicate.reasons,
    status: duplicate.status,
    resolution: duplicate.resolution ?? undefined,
    primaryCandidateId: duplicate.primaryCandidateId == null
      ? undefined
      : String(duplicate.primaryCandidateId),
    detectedAt: duplicate.detectedAt,
    resolvedAt: duplicate.resolvedAt ?? undefined,
    resolvedBy: duplicate.resolvedBy ?? undefined,
  };
}
