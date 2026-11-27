"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import { Button, ErrorState, InputField, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import {
  AcademicLevel,
  CandidateAvailability,
  ConvocatoriesResponse,
  Convocatory,
  Postulation,
  PostulationsResponse,
  Trio,
  TrioCandidatePreview,
  TrioPayload,
} from "@/types";

const ACADEMIC_LEVEL_LABELS: Record<AcademicLevel, string> = {
  secondary: "Bachillerato",
  technical_middle: "Técnico medio",
  technical_higher: "Técnico superior",
  bachelor: "Licenciatura",
  master: "Maestría",
  doctorate: "Doctorado",
};

const AVAILABILITY_LABELS: Record<CandidateAvailability, string> = {
  immediate: "Inmediata",
  fifteen_days: "Hasta 15 días",
  thirty_days: "Hasta 30 días",
  not_specified: "No especificada",
};

export default function CreateTrioPage() {
  return <RequireAuth><CreateTrioContent /></RequireAuth>;
}

function CreateTrioContent() {
  const router = useRouter();
  const { user } = useAuth();
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [callId, setCallId] = useState("");
  const [postulations, setPostulations] = useState<Postulation[]>([]);
  const [candidates, setCandidates] = useState<TrioCandidatePreview[]>([]);
  const [selected, setSelected] = useState<string[]>([]);
  const [name, setName] = useState("");
  const [memberJustifications, setMemberJustifications] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(true);
  const [loadingCandidates, setLoadingCandidates] = useState(false);
  const [calculating, setCalculating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [calculationError, setCalculationError] = useState("");
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const selectedCall = useMemo(
    () => convocatories.find((convocatory) => convocatory.id === callId) ?? null,
    [callId, convocatories],
  );
  const groupedRequirements = useMemo(() => {
    const requirements = selectedCall ? callRequirementLabels(selectedCall) : [];
    return {
      indispensable: requirements.filter((requirement) => requirement.required),
      desirable: requirements.filter((requirement) => !requirement.required),
    };
  }, [selectedCall]);

  const selectedCandidates = useMemo(
    () => selected.flatMap((id) => {
      const candidate = candidates.find((item) => item.postulationId === id);
      return candidate ? [candidate] : [];
    }),
    [selected, candidates],
  );

  const loadConvocatories = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const response = await fetch("/api/convocatories", { cache: "no-store" });
      const data = (await response.json()) as ConvocatoriesResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las convocatorias.");
      setConvocatories(data.convocatories.filter((item) => item.status === "open"));
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar las convocatorias.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void loadConvocatories(); }, [loadConvocatories]);

  async function selectConvocatory(value: string) {
    setCallId(value);
    setSelected([]);
    setMemberJustifications({});
    setCandidates([]);
    setPostulations([]);
    setCalculationError("");
    if (!value) return;
    setLoadingCandidates(true);
    try {
      const response = await fetch(`/api/postulations?callId=${encodeURIComponent(value)}&size=100`, { cache: "no-store" });
      const data = (await response.json()) as PostulationsResponse & { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las postulaciones.");
      setPostulations(data.postulations.filter((item) => item.state === "preselected" || item.state === "in_trio"));
    } catch (loadError) {
      setToast({ type: "error", text: loadError instanceof Error ? loadError.message : "No fue posible cargar candidatos." });
    } finally {
      setLoadingCandidates(false);
    }
  }

  useEffect(() => {
    if (!callId || postulations.length === 0) {
      setCandidates([]);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      setCalculating(true);
      setCalculationError("");
      try {
        const response = await fetch("/api/trios/preview", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ callId, postulationIds: postulations.map((item) => item.id) }),
          signal: controller.signal,
        });
        const data = (await response.json()) as { candidates?: TrioCandidatePreview[]; message?: string };
        if (!response.ok || !data.candidates) {
          throw new Error(data.message ?? "No fue posible calcular el cumplimiento de requisitos.");
        }
        setCandidates(data.candidates);
        const visibleIds = new Set(data.candidates.map((candidate) => candidate.postulationId));
        setSelected((current) => current.filter((id) => visibleIds.has(id)));
        setMemberJustifications((current) => Object.fromEntries(
          Object.entries(current).filter(([id]) => visibleIds.has(id)),
        ));
      } catch (previewError) {
        if (previewError instanceof DOMException && previewError.name === "AbortError") return;
        setCalculationError(previewError instanceof Error
          ? previewError.message
          : "No fue posible calcular el cumplimiento de requisitos.");
      } finally {
        if (!controller.signal.aborted) setCalculating(false);
      }
    }, 250);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [callId, postulations]);

  function toggleCandidate(postulationId: string) {
    setSelected((current) => {
      if (current.includes(postulationId)) {
        setMemberJustifications((justifications) => {
          const updated = { ...justifications };
          delete updated[postulationId];
          return updated;
        });
        return current.filter((item) => item !== postulationId);
      }
      if (current.length === 3) {
        setToast({ type: "error", text: "Una terna sólo puede tener tres integrantes." });
        return current;
      }
      setMemberJustifications((justifications) => ({ ...justifications, [postulationId]: "" }));
      return [...current, postulationId];
    });
  }

  function selectTopCandidates() {
    const topCandidates = candidates.slice(0, 3).map((candidate) => candidate.postulationId);
    if (topCandidates.length < 3) {
      setToast({ type: "error", text: "Se necesitan al menos tres postulaciones con evaluación completada." });
      return;
    }
    setSelected(topCandidates);
    setMemberJustifications((current) => Object.fromEntries(
      topCandidates.map((postulationId) => [postulationId, current[postulationId] ?? ""]),
    ));
    setToast({ type: "success", text: "Se seleccionaron los tres mayores porcentajes de cumplimiento de requisitos." });
  }

  async function create(status: TrioPayload["status"]) {
    const allMembersJustified = selected.every((postulationId) => memberJustifications[postulationId]?.trim());
    if (!name.trim() || !callId || selected.length !== 3 || !allMembersJustified) {
      setToast({ type: "error", text: "Completa los datos y justifica la selección de cada integrante." });
      return;
    }
    setSaving(true);
    try {
      const response = await fetch("/api/trios", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          callId,
          name,
          members: selected.map((postulationId) => ({
            postulationId,
            justification: memberJustifications[postulationId].trim(),
          })),
          status,
          createdBy: user?.fullName ?? "Usuario",
        } satisfies TrioPayload),
      });
      const data = (await response.json()) as { trio?: Trio; message?: string };
      if (!response.ok || !data.trio) throw new Error(data.message ?? "No fue posible crear la terna.");
      router.push(`/home/trios/${data.trio.id}`);
    } catch (saveError) {
      setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible crear la terna." });
    } finally {
      setSaving(false);
    }
  }

  const canSave = Boolean(
    name.trim() && callId && selected.length === 3
      && selected.every((postulationId) => memberJustifications[postulationId]?.trim())
      && !calculating && !calculationError,
  );

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Crear terna">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <button type="button" onClick={() => router.push("/home/trios")} className="mb-4 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a ternas</button>
        <div className="mb-6">
          <h1 className="text-2xl font-bold text-gray-900">Nueva terna</h1>
          <p className="mt-1 text-sm text-gray-500">Compara el cumplimiento de los requisitos declarados en la convocatoria y selecciona tres postulaciones evaluadas.</p>
        </div>
        {loading ? <TableSkeleton rows={4} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={loadConvocatories} /> : null}
        {!loading && !error ? (
          <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
            <div className="space-y-5 xl:col-span-2">
              <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
                <h2 className="font-bold text-gray-900">1. Datos generales</h2>
                <div className="mt-5 grid grid-cols-1 gap-5 md:grid-cols-2">
                  <InputField label="Nombre de la terna" required value={name} onChange={(event) => setName(event.target.value)} placeholder="Ej. Terna Marketing 2026" />
                  <label className="flex flex-col gap-1">
                    <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Convocatoria abierta *</span>
                    <select value={callId} onChange={(event) => void selectConvocatory(event.target.value)} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm">
                      <option value="">Selecciona una convocatoria</option>
                      {convocatories.map((item) => <option key={item.id} value={item.id}>{item.title.replace("Convocatoria para ", "")}</option>)}
                    </select>
                  </label>
                </div>
              </section>

              <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h2 className="font-bold text-gray-900">2. Cumplimiento de requisitos</h2>
                    <p className="mt-1 text-sm text-gray-500">El ranking utiliza únicamente los requisitos de la convocatoria. La completitud del perfil se muestra como referencia y no modifica la posición.</p>
                  </div>
                  <div className="flex items-center gap-3">
                    <Button type="button" variant="secondary" size="sm" disabled={calculating || candidates.length < 3} onClick={selectTopCandidates}>Seleccionar mejores 3</Button>
                    <span className="rounded-full bg-purple-50 px-3 py-1 text-xs font-bold text-purple-700">{selected.length}/3</span>
                  </div>
                </div>

                <div className="mt-5 rounded-2xl border border-purple-100 bg-purple-50/50 p-4">
                  <p className="text-sm font-bold text-gray-800">Requisitos fijados en la convocatoria</p>
                  <p className="mt-1 text-xs text-gray-500">Cada condición se comprueba automáticamente contra la hoja de vida y los documentos del candidato.</p>
                  {selectedCall ? (
                    <div className="mt-4 grid grid-cols-1 gap-3 lg:grid-cols-2">
                      <RequirementGroup
                        title="Requisitos indispensables"
                        description="Deben cumplirse para considerar que la postulación está habilitada."
                        requirements={groupedRequirements.indispensable}
                        tone="required"
                      />
                      <RequirementGroup
                        title="Requisitos deseables"
                        description="Mejoran el porcentaje, pero su ausencia no inhabilita la postulación."
                        requirements={groupedRequirements.desirable}
                        tone="desirable"
                      />
                    </div>
                  ) : null}
                  {!calculating && callId && postulations.length > 0 ? <p className="mt-4 text-xs font-semibold text-purple-700">{candidates.length} de {postulations.length} postulaciones tienen evaluación completada y fueron calculadas.</p> : null}
                </div>

                {loadingCandidates || calculating ? <div className="mt-5"><TableSkeleton rows={3} /></div> : null}
                {!loadingCandidates && !callId ? <p className="mt-6 rounded-xl bg-gray-50 p-5 text-center text-sm text-gray-500">Selecciona una convocatoria para cargar las postulaciones.</p> : null}
                {!loadingCandidates && callId && postulations.length === 0 ? <p className="mt-6 rounded-xl border border-amber-100 bg-amber-50 p-4 text-sm text-amber-700">La convocatoria todavía no tiene candidatos preseleccionados.</p> : null}
                {calculationError ? <div className="mt-6 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-red-100 bg-red-50 p-4 text-sm text-red-700"><span>{calculationError}</span><Button size="sm" variant="ghost" onClick={() => router.push("/home/evaluations")}>Ir a evaluaciones</Button></div> : null}

                <div className="mt-5 space-y-3">
                  {!calculating && candidates.map((candidate, index) => {
                    const checked = selected.includes(candidate.postulationId);
                    return (
                      <button key={candidate.postulationId} type="button" onClick={() => toggleCandidate(candidate.postulationId)} className={`w-full rounded-xl border p-4 text-left transition ${checked ? "border-[var(--ucb-purple)] bg-purple-50" : "border-gray-100 hover:border-purple-200"}`}>
                        <div className="flex items-center justify-between gap-4">
                          <div className="flex min-w-0 items-center gap-3">
                            <span className={`flex h-5 w-5 shrink-0 items-center justify-center rounded border text-xs ${checked ? "border-[var(--ucb-purple)] bg-[var(--ucb-purple)] text-white" : "border-gray-300"}`}>{checked ? "✓" : ""}</span>
                            <div className="min-w-0">
                              <p className="truncate font-semibold text-gray-800">{candidate.candidateName}</p>
                              <p className="mt-1 text-xs text-gray-400">Postulación {candidate.postulationId} · Posición por requisitos {index + 1}</p>
                              <p className="mt-1 truncate text-xs text-gray-500">{candidate.highestAcademicLevel ? ACADEMIC_LEVEL_LABELS[candidate.highestAcademicLevel] : "Sin nivel formal clasificado"} · {candidate.experienceYears.toFixed(1)} años · {AVAILABILITY_LABELS[candidate.availability]}</p>
                              <p className="mt-1 truncate text-xs text-gray-400">{candidate.educationSummary}</p>
                            </div>
                          </div>
                          <div className="shrink-0 text-right"><p className="text-lg font-bold text-[var(--ucb-purple)]">{candidate.requirementCompliancePercentage.toFixed(1)}%</p><p className="text-[11px] font-semibold text-gray-400">requisitos</p></div>
                        </div>
                        <div className="mt-3 grid grid-cols-2 gap-2 rounded-lg bg-gray-50 p-3 text-xs">
                          <span><strong>{candidate.requirementCompliancePercentage.toFixed(1)}%</strong> cumplimiento de requisitos</span>
                          <span><strong>{candidate.profileCompletionPercentage.toFixed(1)}%</strong> completitud del perfil</span>
                        </div>
                        <div className="mt-3 grid grid-cols-1 gap-3 lg:grid-cols-2">
                          <CandidateRequirementGroup
                            title="Indispensables"
                            requirements={candidate.requirementResults.filter((requirement) => requirement.required)}
                            tone="required"
                          />
                          <CandidateRequirementGroup
                            title="Deseables"
                            requirements={candidate.requirementResults.filter((requirement) => !requirement.required)}
                            tone="desirable"
                          />
                        </div>
                        <p className={`mt-3 text-xs font-semibold ${candidate.mandatoryRequirementsMet ? "text-green-700" : "text-red-700"}`}>{candidate.mandatoryRequirementsMet ? "Cumple todos los requisitos indispensables" : "Tiene requisitos indispensables pendientes"}</p>
                      </button>
                    );
                  })}
                </div>
              </section>

              <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
                <h2 className="font-bold text-gray-900">3. Justificación de integrantes</h2>
                <p className="mt-1 text-sm text-gray-500">Explica individualmente por qué cada candidato debe formar parte de la terna.</p>
                {selectedCandidates.length === 0 ? <p className="mt-5 rounded-xl bg-gray-50 p-5 text-center text-sm text-gray-400">Selecciona integrantes para registrar sus justificaciones.</p> : null}
                <div className="mt-5 space-y-4">
                  {selectedCandidates.map((candidate, index) => (
                    <label key={candidate.postulationId} className="block rounded-xl border border-gray-100 p-4">
                      <span className="text-sm font-semibold text-gray-800">{index + 1}. {candidate.candidateName}</span>
                      <span className="ml-2 text-xs font-medium text-[var(--ucb-purple)]">{candidate.requirementCompliancePercentage.toFixed(1)}% requisitos · {candidate.profileCompletionPercentage.toFixed(1)}% perfil</span>
                      <textarea rows={3} required value={memberJustifications[candidate.postulationId] ?? ""} onChange={(event) => setMemberJustifications((current) => ({ ...current, [candidate.postulationId]: event.target.value }))} placeholder="Justifica la selección de este candidato..." className="mt-3 w-full rounded-xl border border-gray-200 px-3 py-2.5 text-sm" />
                    </label>
                  ))}
                </div>
              </section>
            </div>

            <aside className="h-fit rounded-2xl border border-gray-100 bg-white p-6 shadow-sm xl:sticky xl:top-20">
              <h2 className="font-bold text-gray-900">Resumen</h2>
              <p className="mt-1 text-xs text-gray-400">La terna guardará el cumplimiento de requisitos y la completitud del perfil de cada integrante.</p>
              <div className="mt-5 space-y-3">
                {selectedCandidates.map((candidate, index) => <div key={candidate.postulationId} className="flex gap-3 rounded-xl bg-gray-50 p-3"><span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-purple-100 text-xs font-bold text-purple-700">{index + 1}</span><div className="min-w-0"><p className="truncate text-sm font-semibold text-gray-800">{candidate.candidateName}</p><p className="mt-1 text-xs text-gray-400">{candidate.requirementCompliancePercentage.toFixed(1)}% requisitos · {candidate.profileCompletionPercentage.toFixed(1)}% perfil</p><p className={`mt-1 truncate text-xs ${memberJustifications[candidate.postulationId]?.trim() ? "text-green-600" : "text-amber-600"}`}>{memberJustifications[candidate.postulationId]?.trim() ? "Justificación registrada" : "Justificación pendiente"}</p></div></div>)}
                {selectedCandidates.length === 0 ? <p className="py-6 text-center text-sm text-gray-400">Aún no seleccionaste integrantes.</p> : null}
              </div>
              <div className="mt-6 space-y-3 border-t border-gray-100 pt-5">
                <Button fullWidth variant="secondary" disabled={!canSave} loading={saving} onClick={() => void create("draft")}>Guardar borrador</Button>
                <Button fullWidth disabled={!canSave} loading={saving} onClick={() => void create("submitted")}>Crear y enviar a revisión</Button>
              </div>
            </aside>
          </div>
        ) : null}
      </div>
    </AppShell>
  );
}

function callRequirementLabels(call: Convocatory): Array<{ label: string; required: boolean }> {
  const requirements: Array<{ label: string; required: boolean }> = [];
  for (const type of ["undergraduate", "postgraduate"] as const) {
    for (const required of [true, false]) {
      const alternatives = call.academicRequirements.filter((item) => item.type === type && item.required === required).map((item) => item.description);
      if (alternatives.length > 0) requirements.push({ label: `${type === "undergraduate" ? "Pregrado" : "Postgrado"}: ${alternatives.join(" / ")}`, required });
    }
  }
  if (call.minimumProfessionalExperienceMonths > 0) requirements.push({ label: `${formatRequirementMonths(call.minimumProfessionalExperienceMonths)} de experiencia profesional`, required: true });
  if (call.minimumTeachingExperienceMonths > 0) requirements.push({ label: `${formatRequirementMonths(call.minimumTeachingExperienceMonths)} de experiencia docente`, required: true });
  if (call.higherEducationDiplomaRequired) requirements.push({ label: "Diplomado en Educación Superior o equivalente", required: true });
  call.documentRequirements.forEach((document) => requirements.push({ label: document.label, required: document.required }));
  return requirements;
}

function RequirementGroup({
  title,
  description,
  requirements,
  tone,
}: {
  title: string;
  description: string;
  requirements: Array<{ label: string; required: boolean }>;
  tone: "required" | "desirable";
}) {
  const styles = tone === "required"
    ? { panel: "border-purple-200 bg-white", count: "bg-purple-100 text-purple-800", item: "border-purple-100 bg-purple-50 text-purple-800", icon: "!" }
    : { panel: "border-gray-200 bg-white", count: "bg-gray-100 text-gray-700", item: "border-gray-100 bg-gray-50 text-gray-700", icon: "+" };
  return (
    <section className={`rounded-xl border p-4 ${styles.panel}`}>
      <div className="flex items-start justify-between gap-3">
        <div>
          <h3 className="text-sm font-bold text-gray-900">{title}</h3>
          <p className="mt-1 text-xs leading-5 text-gray-500">{description}</p>
        </div>
        <span className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-bold ${styles.count}`}>{requirements.length}</span>
      </div>
      {requirements.length > 0 ? (
        <ul className="mt-3 space-y-2">
          {requirements.map((requirement) => (
            <li key={requirement.label} className={`flex items-start gap-2 rounded-lg border px-3 py-2 text-xs font-semibold leading-5 ${styles.item}`}>
              <span className="mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded-full border border-current text-[10px]">{styles.icon}</span>
              <span>{requirement.label}</span>
            </li>
          ))}
        </ul>
      ) : <p className="mt-3 rounded-lg bg-gray-50 px-3 py-3 text-xs text-gray-400">No se configuraron requisitos en este grupo.</p>}
    </section>
  );
}

function CandidateRequirementGroup({
  title,
  requirements,
  tone,
}: {
  title: string;
  requirements: TrioCandidatePreview["requirementResults"];
  tone: "required" | "desirable";
}) {
  const met = requirements.filter((requirement) => requirement.met).length;
  const panelStyle = tone === "required"
    ? "border-purple-100 bg-purple-50/40"
    : "border-gray-200 bg-gray-50/70";
  const countStyle = tone === "required"
    ? "bg-purple-100 text-purple-800"
    : "bg-gray-200 text-gray-700";
  return (
    <section className={`rounded-xl border p-3 ${panelStyle}`}>
      <div className="flex items-center justify-between gap-3">
        <h4 className="text-xs font-bold uppercase tracking-wide text-gray-700">{title}</h4>
        <span className={`rounded-full px-2 py-0.5 text-[11px] font-bold ${countStyle}`}>{met}/{requirements.length}</span>
      </div>
      {requirements.length > 0 ? (
        <div className="mt-2 flex flex-wrap gap-2">
          {requirements.map((requirement) => (
            <span
              key={requirement.code}
              title={requirement.evidence}
              className={`rounded-full px-2.5 py-1 text-[11px] font-semibold ${requirement.met ? "bg-green-100 text-green-800" : requirement.required ? "bg-red-100 text-red-800" : "bg-amber-100 text-amber-800"}`}
            >
              {requirement.met ? "✓" : "×"} {requirement.label}
            </span>
          ))}
        </div>
      ) : <p className="mt-2 text-xs text-gray-400">Sin requisitos en este grupo.</p>}
    </section>
  );
}

function formatRequirementMonths(months: number) {
  const years = Math.floor(months / 12);
  const remainder = months % 12;
  if (years === 0) return `${months} ${months === 1 ? "mes" : "meses"}`;
  if (remainder === 0) return `${years} ${years === 1 ? "año" : "años"}`;
  return `${years} ${years === 1 ? "año" : "años"} y ${remainder} ${remainder === 1 ? "mes" : "meses"}`;
}
