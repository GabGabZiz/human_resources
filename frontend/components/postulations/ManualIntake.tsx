"use client";

import { useEffect, useMemo, useState } from "react";
import { Button, FormValidationSummary } from "@/components/ui";
import { getPresentDateLimit } from "@/lib/dates";
import { focusFirstInvalidField } from "@/lib/validation";
import {
  AcademicDepartmentOption,
  Candidate,
  CandidateResume,
  CandidateResumesResponse,
  CandidatesResponse,
  Convocatory,
  ConvocatoriesResponse,
  Postulation,
  PostulationsResponse,
} from "@/types";
import { SectionCard, StepIndicator, SuccessPanel } from "./IntakeWizard";

interface ManualForm {
  candidateId: string;
  resumeId: string;
  callId: string;
  receptionDate: string;
  observations: string;
}

const EMPTY_FORM: ManualForm = {
  candidateId: "",
  resumeId: "",
  callId: "",
  receptionDate: getPresentDateLimit(),
  observations: "",
};

export default function ManualIntake() {
  const [step, setStep] = useState(1);
  const [form, setForm] = useState(EMPTY_FORM);
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [resumes, setResumes] = useState<CandidateResume[]>([]);
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [departments, setDepartments] = useState<AcademicDepartmentOption[]>([]);
  const [departmentFilter, setDepartmentFilter] = useState("");
  const [existingPostulations, setExistingPostulations] = useState<Postulation[]>([]);
  const [loadingOptions, setLoadingOptions] = useState(true);
  const [searchingCandidates, setSearchingCandidates] = useState(false);
  const [loadingResumes, setLoadingResumes] = useState(false);
  const [resumesLoadedFor, setResumesLoadedFor] = useState("");
  const [resumeReloadKey, setResumeReloadKey] = useState(0);
  const [resumeLoadError, setResumeLoadError] = useState("");
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState("");
  const [created, setCreated] = useState<Postulation | null>(null);
  const [candidateSearch, setCandidateSearch] = useState("");
  const [callSearch, setCallSearch] = useState("");

  useEffect(() => {
    let active = true;
    async function loadOptions() {
      try {
        const [candidateResponse, callResponse, postulationResponse, departmentResponse] = await Promise.all([
          fetch("/api/candidates?size=20&sort=names,asc", { cache: "no-store" }),
          fetch("/api/convocatories", { cache: "no-store" }),
          fetch("/api/postulations?size=1000", { cache: "no-store" }),
          fetch("/api/convocatory-catalogs/departments", { cache: "no-store" }),
        ]);
        const candidateData = (await candidateResponse.json()) as CandidatesResponse & { message?: string };
        const callData = (await callResponse.json()) as ConvocatoriesResponse & { message?: string };
        const postulationData = (await postulationResponse.json()) as PostulationsResponse & { message?: string };
        const departmentData = (await departmentResponse.json()) as {
          options?: Array<{ id: number; code: string; name: string }>;
          message?: string;
        };
        if (!candidateResponse.ok) throw new Error(candidateData.message ?? "No fue posible cargar candidatos.");
        if (!callResponse.ok) throw new Error(callData.message ?? "No fue posible cargar convocatorias.");
        if (!postulationResponse.ok) throw new Error(postulationData.message ?? "No fue posible verificar postulaciones existentes.");
        if (!departmentResponse.ok) throw new Error(departmentData.message ?? "No fue posible cargar las carreras.");
        if (active) {
          setCandidates(candidateData.candidates);
          setConvocatories(callData.convocatories.filter((item) => item.status === "open"));
          setExistingPostulations(postulationData.postulations);
          setDepartments((departmentData.options ?? []).map((item) => ({ ...item, id: String(item.id) })));
        }
      } catch (error) {
        if (active) setSaveError(error instanceof Error ? error.message : "No fue posible cargar los datos.");
      } finally {
        if (active) setLoadingOptions(false);
      }
    }
    void loadOptions();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (loadingOptions || form.candidateId) {
      setSearchingCandidates(false);
      return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      setSearchingCandidates(true);
      try {
        const params = new URLSearchParams({ size: "20", sort: "names,asc" });
        if (candidateSearch.trim()) params.set("q", candidateSearch.trim());
        const response = await fetch(`/api/candidates?${params.toString()}`, {
          cache: "no-store",
          signal: controller.signal,
        });
        const data = (await response.json()) as CandidatesResponse & { message?: string };
        if (!response.ok) throw new Error(data.message ?? "No fue posible buscar candidatos.");
        setCandidates(data.candidates);
        setSaveError("");
      } catch (error) {
        if (error instanceof DOMException && error.name === "AbortError") return;
        setSaveError(error instanceof Error ? error.message : "No fue posible buscar candidatos.");
      } finally {
        if (!controller.signal.aborted) setSearchingCandidates(false);
      }
    }, 250);
    return () => { window.clearTimeout(timer); controller.abort(); };
  }, [candidateSearch, form.candidateId, loadingOptions]);

  useEffect(() => {
    if (!form.candidateId) {
      setResumes([]);
      setResumesLoadedFor("");
      setResumeLoadError("");
      setForm((current) => ({ ...current, resumeId: "" }));
      return;
    }
    let active = true;
    setResumes([]);
    setResumesLoadedFor("");
    setResumeLoadError("");
    setForm((current) => ({ ...current, resumeId: "" }));
    setLoadingResumes(true);
    void fetch(`/api/candidates/${form.candidateId}/resumes`, { cache: "no-store" })
      .then(async (response) => {
        const data = (await response.json()) as CandidateResumesResponse & { message?: string };
        if (!response.ok) throw new Error(data.message ?? "No fue posible cargar las hojas de vida.");
        if (active) {
          const ordered = [...data.resumes].sort((left, right) => right.version - left.version);
          setResumes(ordered);
          setResumesLoadedFor(form.candidateId);
          setForm((current) => ({ ...current, resumeId: ordered[0]?.id ?? "" }));
        }
      })
      .catch((error) => {
        if (active) {
          setResumesLoadedFor(form.candidateId);
          setResumeLoadError(error instanceof Error ? error.message : "No fue posible cargar las hojas de vida.");
        }
      })
      .finally(() => { if (active) setLoadingResumes(false); });
    return () => { active = false; };
  }, [form.candidateId, resumeReloadKey]);

  const selectedCandidate = useMemo(
    () => candidates.find((item) => item.id === form.candidateId),
    [candidates, form.candidateId],
  );
  const selectedCall = useMemo(
    () => convocatories.find((item) => item.id === form.callId),
    [convocatories, form.callId],
  );
  const selectedResume = useMemo(
    () => resumes.find((item) => item.id === form.resumeId),
    [resumes, form.resumeId],
  );
  const occupiedCallIds = useMemo(
    () => new Set(existingPostulations.filter((item) => item.candidateId === form.candidateId).map((item) => item.callId)),
    [existingPostulations, form.candidateId],
  );
  const candidateOptions = useMemo<SearchableOption[]>(
    () => candidates.map((item) => ({
      value: item.id,
      label: item.name,
      description: `Documento ${item.documentNumber}`,
      searchText: `${item.name} ${item.documentNumber}`,
    })),
    [candidates],
  );
  const callOptions = useMemo<SearchableOption[]>(
    () => convocatories
      .filter((item) => !departmentFilter || item.departmentId === departmentFilter)
      .map((item) => {
        const department = departments.find((option) => option.id === item.departmentId);
        return {
          value: item.id,
          label: item.title,
          description: occupiedCallIds.has(item.id)
            ? "El candidato ya tiene una postulación en esta convocatoria"
            : [department?.name, item.subjectName, item.unit].filter(Boolean).join(" · "),
          searchText: `${item.title} ${department?.name ?? ""} ${department?.code ?? ""} ${item.subjectName} ${item.unit} ${item.callCode}`,
          disabled: occupiedCallIds.has(item.id),
        };
      }),
    [convocatories, departmentFilter, departments, occupiedCallIds],
  );

  function setField(key: keyof ManualForm, value: string) {
    setForm((current) => {
      if (key === "candidateId") {
        const candidateCallIds = new Set(existingPostulations.filter((item) => item.candidateId === value).map((item) => item.callId));
        return { ...current, candidateId: value, callId: candidateCallIds.has(current.callId) ? "" : current.callId };
      }
      return { ...current, [key]: value };
    });
    setErrors((current) => ({ ...current, [key]: "" }));
    setSaveError("");
  }

  function validateStep() {
    const next: Record<string, string> = {};
    if (step === 1) {
      if (!form.candidateId) next.candidateId = "Selecciona un candidato.";
      else if (loadingResumes || resumesLoadedFor !== form.candidateId) {
        next.candidateId = "Espera mientras se verifican sus hojas de vida.";
      } else if (resumeLoadError) {
        next.candidateId = resumeLoadError;
      } else if (resumes.length === 0) {
        next.candidateId = "Este candidato no tiene una hoja de vida registrada.";
      }
      if (!form.callId) next.callId = "Selecciona una convocatoria abierta.";
      if (!form.resumeId) next.resumeId = "El candidato necesita una hoja de vida.";
      if (!form.receptionDate) next.receptionDate = "La fecha es obligatoria.";
      else if (form.receptionDate > getPresentDateLimit()) next.receptionDate = "La fecha de recepción no puede estar en el futuro.";
    }
    setErrors(next);
    if (Object.keys(next).length > 0) focusFirstInvalidField(next);
    return Object.keys(next).length === 0;
  }

  function nextStep() {
    if (validateStep()) setStep((current) => current + 1);
  }

  async function save() {
    setSaving(true);
    setSaveError("");
    try {
      const response = await fetch("/api/postulations", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          callId: form.callId,
          resumeId: form.resumeId,
          receptionDate: form.receptionDate,
          observations: form.observations,
        }),
      });
      const data = (await response.json()) as { postulation?: Postulation; message?: string };
      if (!response.ok || !data.postulation) throw new Error(data.message ?? "No fue posible guardar.");
      setCreated(data.postulation);
    } catch (error) {
      setSaveError(error instanceof Error ? error.message : "No fue posible guardar la postulación.");
    } finally {
      setSaving(false);
    }
  }

  function reset() {
    setForm({ ...EMPTY_FORM, receptionDate: getPresentDateLimit() });
    setCandidateSearch("");
    setCallSearch("");
    setDepartmentFilter("");
    setResumes([]);
    setStep(1);
    setErrors({});
    setSaveError("");
    setCreated(null);
  }

  if (created) {
    return <SuccessPanel title="Postulación registrada" description={`${created.candidateName} fue registrado en ${created.convocatoryTitle} con estado Recibida.`} onAgain={reset} />;
  }

  return (
    <div>
      <StepIndicator steps={["Datos de postulación", "Confirmación"]} current={step} />

      {step === 1 ? (
        <SectionCard title="Datos de postulación" description="Selecciona el candidato, su hoja de vida y la convocatoria sin volver a registrar sus datos personales.">
          <FormValidationSummary errors={errors} />
          <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
            <SearchableSelectField
              name="candidateId"
              label="Candidato"
              placeholder={loadingOptions ? "Cargando candidatos..." : "Buscar por nombre o documento"}
              value={form.candidateId}
              query={candidateSearch}
              options={candidateOptions}
              error={errors.candidateId}
              disabled={loadingOptions}
              loading={searchingCandidates}
              onQueryChange={(value) => {
                setCandidateSearch(value);
                if (form.candidateId) {
                  setField("candidateId", "");
                  setField("callId", "");
                  setCallSearch("");
                }
              }}
              onSelect={(option) => {
                setCandidateSearch(option.label);
                setField("candidateId", option.value);
                setField("callId", "");
                setCallSearch("");
              }}
            />
            <label className="flex flex-col gap-1">
              <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Carrera</span>
              <select
                value={departmentFilter}
                disabled={loadingOptions || !form.candidateId}
                onChange={(event) => {
                  const nextDepartmentId = event.target.value;
                  setDepartmentFilter(nextDepartmentId);
                  if (selectedCall && nextDepartmentId && selectedCall.departmentId !== nextDepartmentId) {
                    setField("callId", "");
                    setCallSearch("");
                  }
                }}
                className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20 disabled:bg-gray-50 disabled:text-gray-400"
              >
                <option value="">Todas las carreras</option>
                {departments.map((department) => <option key={department.id} value={department.id}>{department.code} · {department.name}</option>)}
              </select>
            </label>
            <SearchableSelectField
              name="callId"
              label="Convocatoria abierta"
              placeholder={loadingOptions ? "Cargando convocatorias..." : form.candidateId ? "Buscar convocatoria por título" : "Selecciona primero un candidato"}
              value={form.callId}
              query={callSearch}
              options={callOptions}
              error={errors.callId}
              disabled={loadingOptions || !form.candidateId}
              onQueryChange={(value) => {
                setCallSearch(value);
                if (form.callId) setField("callId", "");
              }}
              onSelect={(option) => {
                setCallSearch(option.label);
                setField("callId", option.value);
              }}
            />
          </div>
          {form.candidateId && loadingResumes ? <p className="mt-4 rounded-lg bg-blue-50 px-4 py-3 text-sm text-blue-700">Verificando las hojas de vida de este candidato…</p> : null}
          {form.candidateId && !loadingResumes && resumesLoadedFor === form.candidateId && resumes.length > 0 ? <p className="mt-4 rounded-lg bg-green-50 px-4 py-3 text-sm text-green-700">Se seleccionó automáticamente la versión más reciente. Puedes cambiarla antes de continuar.</p> : null}
          {form.candidateId && !loadingResumes && resumesLoadedFor === form.candidateId && resumes.length === 0 && !resumeLoadError ? <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-lg bg-amber-50 px-4 py-3 text-sm text-amber-700"><span>Este candidato no tiene una hoja de vida asociada.</span><a className="font-semibold underline" href="/home/resumes">Gestionar hojas de vida</a></div> : null}
          {form.candidateId && !loadingResumes && resumeLoadError ? <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700"><span>{resumeLoadError}</span><button type="button" className="font-semibold underline" onClick={() => setResumeReloadKey((current) => current + 1)}>Reintentar</button></div> : null}
          {!loadingOptions && convocatories.length === 0 ? <p className="mt-4 rounded-lg bg-amber-50 px-4 py-3 text-sm text-amber-700">No hay convocatorias abiertas. Abre una convocatoria antes de registrar postulaciones.</p> : null}
          <div className="mt-5 grid grid-cols-1 gap-5 md:grid-cols-2">
            <SelectField name="resumeId" label="Versión de hoja de vida" value={form.resumeId} error={errors.resumeId} disabled={loadingResumes} onChange={(value) => setField("resumeId", value)}>
              <option value="">{loadingResumes ? "Cargando hojas de vida..." : "Selecciona una versión"}</option>
              {resumes.map((item) => <option key={item.id} value={item.id}>Versión {item.version} · {item.date}{item.fileName ? ` · ${item.fileName}` : " · sin PDF"}</option>)}
            </SelectField>
            <label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Fecha de recepción</span><input name="receptionDate" aria-invalid={Boolean(errors.receptionDate)} type="date" max={getPresentDateLimit()} value={form.receptionDate} onChange={(event) => setField("receptionDate", event.target.value)} className={`rounded-lg border px-3 py-2.5 text-sm ${errors.receptionDate ? "border-red-400" : "border-gray-200"}`} />{errors.receptionDate ? <span className="text-xs text-red-600">{errors.receptionDate}</span> : null}</label>
            <label className="flex flex-col gap-1 md:col-span-2"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Observaciones</span><textarea rows={4} maxLength={10000} value={form.observations} onChange={(event) => setField("observations", event.target.value)} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm" /></label>
          </div>
          <div className="mt-4 flex justify-end"><button type="button" className="text-sm font-semibold text-[var(--ucb-purple)] underline" disabled={loadingResumes} onClick={() => setResumeReloadKey((current) => current + 1)}>Actualizar hojas de vida</button></div>
          {saveError ? <p className="mt-4 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{saveError}</p> : null}
        </SectionCard>
      ) : null}

      {step === 2 ? (
        <SectionCard title="Confirma la postulación" description="Revisa la información antes de crear el registro en el backend.">
          <dl className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <Summary label="Candidato" value={selectedCandidate?.name ?? ""} />
            <Summary label="Documento" value={selectedCandidate?.documentNumber ?? ""} />
            <Summary label="Convocatoria" value={selectedCall?.title ?? ""} />
            <Summary label="Hoja de vida" value={selectedResume ? `Versión ${selectedResume.version}` : ""} />
            <Summary label="Fecha de recepción" value={form.receptionDate} />
          </dl>
          {form.observations ? <div className="mt-5 rounded-xl bg-gray-50 p-4"><p className="text-xs font-semibold uppercase tracking-wide text-gray-400">Observaciones</p><p className="mt-2 whitespace-pre-line text-sm text-gray-700">{form.observations}</p></div> : null}
          {saveError ? <p className="mt-5 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{saveError}</p> : null}
        </SectionCard>
      ) : null}

      <div className="mt-5 flex justify-between">
        <Button variant="ghost" disabled={step === 1 || saving} onClick={() => setStep((current) => current - 1)}>Anterior</Button>
        {step < 2 ? <Button disabled={loadingOptions || loadingResumes} onClick={nextStep}>Continuar</Button> : <Button loading={saving} onClick={save}>Registrar postulación</Button>}
      </div>
    </div>
  );
}

function SelectField({ name, label, value, error, disabled, onChange, children }: { name: string; label: string; value: string; error?: string; disabled?: boolean; onChange: (value: string) => void; children: React.ReactNode }) {
  return <label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span><select name={name} aria-invalid={Boolean(error)} value={value} disabled={disabled} onChange={(event) => onChange(event.target.value)} className={`rounded-lg border bg-white px-3 py-2.5 text-sm outline-none focus:ring-2 disabled:bg-gray-50 ${error ? "border-red-400 focus:ring-red-400/20" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20"}`}>{children}</select>{error ? <span className="text-xs text-red-600">{error}</span> : null}</label>;
}

interface SearchableOption {
  value: string;
  label: string;
  description?: string;
  searchText?: string;
  disabled?: boolean;
}

function SearchableSelectField({
  name,
  label,
  placeholder,
  value,
  query,
  options,
  error,
  disabled,
  loading = false,
  onQueryChange,
  onSelect,
}: {
  name: string;
  label: string;
  placeholder: string;
  value: string;
  query: string;
  options: SearchableOption[];
  error?: string;
  disabled?: boolean;
  loading?: boolean;
  onQueryChange: (value: string) => void;
  onSelect: (option: SearchableOption) => void;
}) {
  const [open, setOpen] = useState(false);
  const [activeIndex, setActiveIndex] = useState(0);
  const normalizedQuery = normalizeSearch(query);
  const filtered = options
    .filter((option) => !normalizedQuery || normalizeSearch(option.searchText ?? `${option.label} ${option.description ?? ""}`).includes(normalizedQuery))
    .slice(0, 20);
  const listboxId = `${name}-search-results`;

  function selectOption(option: SearchableOption) {
    if (option.disabled) return;
    onSelect(option);
    setOpen(false);
    setActiveIndex(0);
  }

  return (
    <label className="relative flex flex-col gap-1">
      <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span>
      <span className="relative">
        <svg aria-hidden="true" className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="m21 21-4.35-4.35m1.35-5.65a7 7 0 1 1-14 0 7 7 0 0 1 14 0Z" /></svg>
        <input
          name={name}
          role="combobox"
          autoComplete="off"
          aria-autocomplete="list"
          aria-expanded={open}
          aria-controls={listboxId}
          aria-invalid={Boolean(error)}
          disabled={disabled}
          placeholder={placeholder}
          value={query}
          onFocus={() => { setOpen(true); setActiveIndex(0); }}
          onChange={(event) => { onQueryChange(event.target.value); setOpen(true); setActiveIndex(0); }}
          onBlur={() => window.setTimeout(() => setOpen(false), 100)}
          onKeyDown={(event) => {
            if (event.key === "ArrowDown") {
              event.preventDefault();
              setOpen(true);
              setActiveIndex((current) => Math.min(current + 1, Math.max(filtered.length - 1, 0)));
            } else if (event.key === "ArrowUp") {
              event.preventDefault();
              setActiveIndex((current) => Math.max(current - 1, 0));
            } else if (event.key === "Enter" && open && filtered[activeIndex]) {
              event.preventDefault();
              selectOption(filtered[activeIndex]);
            } else if (event.key === "Escape") {
              setOpen(false);
            }
          }}
          className={`w-full rounded-lg border bg-white py-2.5 pl-9 pr-3 text-sm outline-none focus:ring-2 disabled:bg-gray-50 disabled:text-gray-400 ${error ? "border-red-400 focus:ring-red-400/20" : value ? "border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20"}`}
        />
      </span>
      {open && !disabled ? (
        <ul id={listboxId} role="listbox" className="absolute left-0 right-0 top-full z-30 mt-1 max-h-64 overflow-y-auto rounded-xl border border-gray-200 bg-white p-1 shadow-xl">
          {loading ? <li className="px-3 py-4 text-center text-sm text-gray-400">Buscando candidatos...</li> : filtered.length > 0 ? filtered.map((option, index) => (
            <li
              key={option.value}
              role="option"
              aria-selected={value === option.value}
              aria-disabled={option.disabled}
              onMouseDown={(event) => { event.preventDefault(); selectOption(option); }}
              className={`rounded-lg px-3 py-2.5 ${option.disabled ? "cursor-not-allowed bg-gray-50 text-gray-400" : "cursor-pointer"} ${!option.disabled && index === activeIndex ? "bg-purple-50 text-[var(--ucb-purple)]" : "text-gray-800"}`}
            >
              <span className="block text-sm font-semibold">{option.label}</span>
              {option.description ? <span className="mt-0.5 block text-xs text-gray-500">{option.description}</span> : null}
            </li>
          )) : <li className="px-3 py-4 text-center text-sm text-gray-400">No se encontraron resultados.</li>}
        </ul>
      ) : null}
      {error ? <span className="text-xs text-red-600">{error}</span> : null}
    </label>
  );
}

function normalizeSearch(value: string) {
  return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
}

function Summary({ label, value }: { label: string; value: string }) {
  return <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</dt><dd className="mt-1 text-sm font-medium text-gray-800">{value || "—"}</dd></div>;
}
