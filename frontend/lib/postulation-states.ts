import { PostulationState } from "@/types";

export const POSTULATION_STATE_OPTIONS: ReadonlyArray<{
  value: PostulationState;
  label: string;
}> = [
  { value: "received", label: "Recibida" },
  { value: "in_review", label: "En revisión" },
  { value: "observed", label: "Observada" },
  { value: "preselected", label: "Preseleccionada" },
  { value: "in_trio", label: "En terna" },
  { value: "approved", label: "Aprobada" },
  { value: "rejected", label: "Rechazada" },
  { value: "closed", label: "Cerrada" },
];

export const POSTULATION_STATE_LABELS: Record<PostulationState, string> =
  Object.fromEntries(
    POSTULATION_STATE_OPTIONS.map(({ value, label }) => [value, label]),
  ) as Record<PostulationState, string>;

export function getAvailablePostulationStates(
  current: PostulationState,
): PostulationState[] {
  const transitions: Record<PostulationState, PostulationState[]> = {
    received: ["in_review", "rejected", "closed"],
    in_review: ["observed", "preselected", "rejected", "closed"],
    observed: ["in_review", "rejected", "closed"],
    preselected: ["in_review", "in_trio", "rejected", "closed"],
    in_trio: ["preselected", "approved", "rejected", "closed"],
    approved: ["closed"],
    rejected: ["in_review", "closed"],
    closed: [],
  };
  return transitions[current];
}
