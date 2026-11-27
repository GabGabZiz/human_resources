"use client";

import { useEffect, useState } from "react";
import { Button, FormValidationSummary, InputField } from "@/components/ui";
import { getPresentDateLimit } from "@/lib/dates";
import { focusFirstInvalidField } from "@/lib/validation";
import {
  CallDocumentCode,
  AcademicDepartmentOption,
  AcademicSubjectOption,
  Convocatory,
  ConvocatoryDocumentRequirement,
  ConvocatoryPayload,
} from "@/types";

interface ConvocatoryFormProps {
  initial?: Convocatory;
  onSubmit: (payload: ConvocatoryPayload) => Promise<void>;
  onCancel: () => void;
  saving: boolean;
}

type FormErrors = Partial<Record<keyof ConvocatoryPayload, string>>;

const EMPTY_FORM: ConvocatoryPayload = {
  title: "",
  description: "",
  requirements: "",
  publicationDate: "",
  deadline: "",
  unit: "",
  status: "draft",
  callCode: "",
  subjectCode: "",
  subjectName: "",
  minimumProfessionalExperienceMonths: 36,
  minimumTeachingExperienceMonths: 24,
  higherEducationDiplomaRequired: true,
  cvFormatVersion: "V.24",
  subjectPlanFormatVersion: "V.24",
  academicRequirements: [],
  documentRequirements: defaultDocumentRequirements(),
  departmentId: "",
  subjectId: "",
};

function defaultDocumentRequirements(): ConvocatoryDocumentRequirement[] {
  return [
    documentRequirement("ucb_resume", "Hoja de vida formato UCB", true, "V.24", 0),
    documentRequirement("subject_plan", "Plan de asignatura", true, "V.24", 1),
    documentRequirement("academic_support", "Respaldos de formación académica", true, "", 2),
    documentRequirement("professional_support", "Respaldos de experiencia profesional", true, "", 3),
    documentRequirement("teaching_support", "Respaldos de experiencia docente universitaria", true, "", 4),
    documentRequirement("identity_copy", "Fotocopia del carnet de identidad", true, "", 5),
  ];
}

function documentRequirement(
  code: CallDocumentCode,
  label: string,
  required: boolean,
  formatVersion: string,
  sortOrder: number,
): ConvocatoryDocumentRequirement {
  return { code, label, required, formatVersion, sortOrder };
}

export default function ConvocatoryForm({
  initial,
  onSubmit,
  onCancel,
  saving,
}: ConvocatoryFormProps) {
  const [today] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<ConvocatoryPayload>(
    initial
      ? {
          title: initial.title,
          description: initial.description,
          requirements: initial.requirements,
          publicationDate: initial.publicationDate,
          deadline: initial.deadline,
          unit: initial.unit,
          status: initial.status,
          callCode: initial.callCode,
          subjectCode: initial.subjectCode,
          subjectName: initial.subjectName,
          minimumProfessionalExperienceMonths: initial.minimumProfessionalExperienceMonths,
          minimumTeachingExperienceMonths: initial.minimumTeachingExperienceMonths,
          higherEducationDiplomaRequired: initial.higherEducationDiplomaRequired,
          cvFormatVersion: initial.cvFormatVersion,
          subjectPlanFormatVersion: initial.subjectPlanFormatVersion,
          academicRequirements: initial.academicRequirements,
          documentRequirements: initial.documentRequirements.length > 0
            ? initial.documentRequirements
            : defaultDocumentRequirements(),
          departmentId: initial.departmentId,
          subjectId: initial.subjectId,
        }
      : {
          ...EMPTY_FORM,
          publicationDate: today,
          academicRequirements: [],
          documentRequirements: EMPTY_FORM.documentRequirements.map((item) => ({ ...item })),
        },
  );
  const [undergraduateOptions, setUndergraduateOptions] = useState<string[]>(() =>
    initial?.academicRequirements
      .filter((item) => item.type === "undergraduate")
      .map((item) => item.description)
      ?? [],
  );
  const [postgraduateOptions, setPostgraduateOptions] = useState<string[]>(() =>
    initial?.academicRequirements
      .filter((item) => item.type === "postgraduate")
      .map((item) => item.description)
      ?? [],
  );
  const [undergraduateDraft, setUndergraduateDraft] = useState("");
  const [postgraduateDraft, setPostgraduateDraft] = useState("");
  const [requirementInputErrors, setRequirementInputErrors] = useState<{
    undergraduate?: string;
    postgraduate?: string;
  }>({});
  const [errors, setErrors] = useState<FormErrors>({});
  const [departments, setDepartments] = useState<AcademicDepartmentOption[]>([]);
  const [subjects, setSubjects] = useState<AcademicSubjectOption[]>([]);
  const [catalogLoading, setCatalogLoading] = useState(true);
  const [catalogError, setCatalogError] = useState("");

  useEffect(() => {
    let active = true;
    async function loadDepartments() {
      try {
        const response = await fetch("/api/convocatory-catalogs/departments", { cache: "no-store" });
        const body = await response.json() as {
          options?: Array<{ id: number; code: string; name: string }>;
          message?: string;
        };
        if (!response.ok) throw new Error(body.message ?? "No fue posible cargar los departamentos.");
        if (active) {
          setDepartments((body.options ?? []).map((item) => ({ ...item, id: String(item.id) })));
        }
      } catch (error) {
        if (active) setCatalogError(error instanceof Error ? error.message : "No fue posible cargar los catálogos.");
      } finally {
        if (active) setCatalogLoading(false);
      }
    }
    void loadDepartments();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    let active = true;
    if (!form.departmentId) {
      setSubjects([]);
      return () => { active = false; };
    }
    async function loadSubjects() {
      setCatalogLoading(true);
      setCatalogError("");
      try {
        const response = await fetch(`/api/convocatory-catalogs/subjects?departmentId=${encodeURIComponent(form.departmentId)}`, { cache: "no-store" });
        const body = await response.json() as {
          options?: Array<{ id: number; departmentId: number; code: string; name: string }>;
          message?: string;
        };
        if (!response.ok) throw new Error(body.message ?? "No fue posible cargar las asignaturas.");
        if (active) {
          setSubjects((body.options ?? []).map((item) => ({
            ...item,
            id: String(item.id),
            departmentId: String(item.departmentId),
          })));
        }
      } catch (error) {
        if (active) setCatalogError(error instanceof Error ? error.message : "No fue posible cargar las asignaturas.");
      } finally {
        if (active) setCatalogLoading(false);
      }
    }
    void loadSubjects();
    return () => { active = false; };
  }, [form.departmentId]);

  function setField<K extends keyof ConvocatoryPayload>(
    key: K,
    value: ConvocatoryPayload[K],
  ) {
    setForm((current) => ({ ...current, [key]: value }));
    setErrors((current) => ({ ...current, [key]: undefined }));
  }

  function validate(undergraduateRequirements = undergraduateOptions) {
    const next: FormErrors = {};
    if (!form.title.trim()) next.title = "El título es obligatorio.";
    if (!form.callCode.trim()) next.callCode = "El número o código de convocatoria es obligatorio.";
    if (!form.departmentId) next.departmentId = "Selecciona un departamento o carrera.";
    if (!form.subjectId) next.subjectId = "Selecciona una asignatura.";
    if (!form.description.trim()) next.description = "La descripción es obligatoria.";
    if (!form.requirements.trim()) next.requirements = "Los requisitos son obligatorios.";
    if (!form.publicationDate) next.publicationDate = "La fecha de publicación es obligatoria.";
    if (!form.deadline) next.deadline = "La fecha límite es obligatoria.";
    if (form.minimumProfessionalExperienceMonths < 0) next.minimumProfessionalExperienceMonths = "El mínimo no puede ser negativo.";
    if (form.minimumTeachingExperienceMonths < 0) next.minimumTeachingExperienceMonths = "El mínimo no puede ser negativo.";
    if (undergraduateRequirements.length === 0) {
      next.academicRequirements = "Registra al menos una formación de pregrado aceptada.";
    }
    if (form.publicationDate && form.deadline && form.deadline < form.publicationDate) {
      next.deadline = "La fecha límite no puede ser anterior a la publicación.";
    }
    setErrors(next);
    if (Object.keys(next).length > 0) focusFirstInvalidField(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const undergraduateDraftError = requirementDraftError(undergraduateOptions, undergraduateDraft);
    const postgraduateDraftError = requirementDraftError(postgraduateOptions, postgraduateDraft);
    if (undergraduateDraftError || postgraduateDraftError) {
      setRequirementInputErrors({
        undergraduate: undergraduateDraftError,
        postgraduate: postgraduateDraftError,
      });
      return;
    }
    const nextUndergraduate = appendRequirementDraft(undergraduateOptions, undergraduateDraft);
    const nextPostgraduate = appendRequirementDraft(postgraduateOptions, postgraduateDraft);
    setUndergraduateOptions(nextUndergraduate);
    setPostgraduateOptions(nextPostgraduate);
    setUndergraduateDraft("");
    setPostgraduateDraft("");
    if (!validate(nextUndergraduate)) return;
    await onSubmit({
      ...form,
      title: form.title.trim(),
      unit: form.unit.trim(),
      description: form.description.trim(),
      requirements: form.requirements.trim(),
      callCode: form.callCode.trim(),
      subjectCode: form.subjectCode.trim(),
      subjectName: form.subjectName.trim(),
      cvFormatVersion:
        form.documentRequirements.find((item) => item.code === "ucb_resume")?.formatVersion.trim() ?? "",
      subjectPlanFormatVersion:
        form.documentRequirements.find((item) => item.code === "subject_plan")?.formatVersion.trim() ?? "",
      academicRequirements: [
        ...nextUndergraduate.map((description, sortOrder) => ({
          type: "undergraduate" as const,
          description,
          required: true,
          sortOrder,
        })),
        ...nextPostgraduate.map((description, index) => ({
          type: "postgraduate" as const,
          description,
          required: false,
          sortOrder: nextUndergraduate.length + index,
        })),
      ],
    });
  }

  function addAcademicRequirement(type: "undergraduate" | "postgraduate") {
    const values = type === "undergraduate" ? undergraduateOptions : postgraduateOptions;
    const draft = type === "undergraduate" ? undergraduateDraft : postgraduateDraft;
    const description = draft.trim();
    if (!description) return;
    const inputError = requirementDraftError(values, description);
    if (inputError) {
      setRequirementInputErrors((current) => ({ ...current, [type]: inputError }));
      return;
    }
    if (type === "undergraduate") {
      setUndergraduateOptions((current) => [...current, description]);
      setUndergraduateDraft("");
      setErrors((current) => ({ ...current, academicRequirements: undefined }));
    } else {
      setPostgraduateOptions((current) => [...current, description]);
      setPostgraduateDraft("");
    }
    setRequirementInputErrors((current) => ({ ...current, [type]: undefined }));
  }

  function updateDocumentRequirement(
    code: CallDocumentCode,
    changes: Partial<ConvocatoryDocumentRequirement>,
  ) {
    setField(
      "documentRequirements",
      form.documentRequirements.map((item) =>
        item.code === code ? { ...item, ...changes } : item,
      ),
    );
  }

  function selectDepartment(departmentId: string) {
    const department = departments.find((item) => item.id === departmentId);
    setForm((current) => ({
      ...current,
      departmentId,
      subjectId: "",
      unit: department?.name ?? "",
      subjectCode: "",
      subjectName: "",
    }));
    setErrors((current) => ({ ...current, departmentId: undefined, subjectId: undefined }));
  }

  function selectSubject(subjectId: string) {
    const subject = subjects.find((item) => item.id === subjectId);
    setForm((current) => ({
      ...current,
      subjectId,
      subjectCode: subject?.code ?? "",
      subjectName: subject?.name ?? "",
    }));
    setErrors((current) => ({ ...current, subjectId: undefined }));
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      <FormValidationSummary errors={errors} />
      <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
        <InputField name="callCode" label="N.º de convocatoria" required maxLength={50} value={form.callCode} onChange={(event) => setField("callCode", event.target.value)} error={errors.callCode} placeholder="Ej. 30H" />
        <CatalogSelectField label="Departamento / carrera" name="departmentId" value={form.departmentId} error={errors.departmentId} disabled={catalogLoading && departments.length === 0} onChange={selectDepartment}>
          <option value="">Selecciona un departamento o carrera</option>
          {departments.map((item) => <option key={item.id} value={item.id}>{item.code} · {item.name}</option>)}
        </CatalogSelectField>
        <CatalogSelectField label="Asignatura" name="subjectId" value={form.subjectId} error={errors.subjectId} disabled={!form.departmentId || catalogLoading} onChange={selectSubject}>
          <option value="">{form.departmentId ? "Selecciona una asignatura" : "Primero selecciona un departamento"}</option>
          {subjects.map((item) => <option key={item.id} value={item.id}>{item.code} · {item.name}</option>)}
        </CatalogSelectField>
        <div className="flex items-end pb-2 text-sm text-gray-500">{form.subjectCode ? `Código seleccionado: ${form.subjectCode}` : "El código se completará automáticamente."}</div>
        <div className="md:col-span-2">
          <InputField name="title" label="Título de la convocatoria" required maxLength={200} value={form.title} onChange={(event) => setField("title", event.target.value)} error={errors.title} placeholder="Ej. Analista de Recursos Humanos" />
        </div>
        <label className="flex flex-col gap-1">
          <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Estado inicial</span>
          <select value={form.status} onChange={(event) => setField("status", event.target.value as ConvocatoryPayload["status"])} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20">
            {!initial || initial.status === "draft" ? <option value="draft">Borrador</option> : null}
            {!initial || initial.status === "draft" || initial.status === "open" ? <option value="open">Abierta</option> : null}
            {initial?.status === "closed" ? <option value="closed">Cerrada</option> : null}
          </select>
        </label>
        <InputField name="publicationDate" label="Fecha de publicación" required type="date" value={form.publicationDate} onChange={(event) => setField("publicationDate", event.target.value)} error={errors.publicationDate} />
        <InputField name="deadline" label="Fecha límite" required type="date" min={form.publicationDate || undefined} value={form.deadline} onChange={(event) => setField("deadline", event.target.value)} error={errors.deadline} />
      </div>
      {catalogError ? <p role="alert" className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{catalogError}</p> : null}

      <TextAreaField name="description" label="Descripción" value={form.description} error={errors.description} rows={4} placeholder="Describe el propósito y alcance del puesto." onChange={(value) => setField("description", value)} />
      <section className="space-y-4 rounded-xl border border-gray-200 p-4">
        <div>
          <h3 className="font-semibold text-gray-900">Criterios de habilitación</h3>
          <p className="text-sm text-gray-500">Escribe una alternativa y presiona Enter para agregarla como requisito independiente.</p>
        </div>
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <RequirementListField
            name="undergraduateRequirements"
            label="Formación de pregrado (indispensable)"
            values={undergraduateOptions}
            draft={undergraduateDraft}
            error={errors.academicRequirements ?? requirementInputErrors.undergraduate}
            placeholder="Ej. Ingeniería Comercial"
            onDraftChange={(value) => { setUndergraduateDraft(value); setRequirementInputErrors((current) => ({ ...current, undergraduate: undefined })); }}
            onAdd={() => addAcademicRequirement("undergraduate")}
            onRemove={(index) => setUndergraduateOptions((current) => current.filter((_, itemIndex) => itemIndex !== index))}
          />
          <RequirementListField
            name="postgraduateRequirements"
            label="Formación de postgrado (deseable)"
            values={postgraduateOptions}
            draft={postgraduateDraft}
            error={requirementInputErrors.postgraduate}
            placeholder="Ej. Maestría en Marketing"
            onDraftChange={(value) => { setPostgraduateDraft(value); setRequirementInputErrors((current) => ({ ...current, postgraduate: undefined })); }}
            onAdd={() => addAcademicRequirement("postgraduate")}
            onRemove={(index) => setPostgraduateOptions((current) => current.filter((_, itemIndex) => itemIndex !== index))}
          />
          <InputField name="minimumProfessionalExperienceYears" label="Experiencia profesional mínima (años)" required type="number" min={0} step={0.5} value={String(form.minimumProfessionalExperienceMonths / 12)} onChange={(event) => setField("minimumProfessionalExperienceMonths", yearsToMonths(event.target.value))} error={errors.minimumProfessionalExperienceMonths} />
          <InputField name="minimumTeachingExperienceYears" label="Experiencia docente mínima (años)" required type="number" min={0} step={0.5} value={String(form.minimumTeachingExperienceMonths / 12)} onChange={(event) => setField("minimumTeachingExperienceMonths", yearsToMonths(event.target.value))} error={errors.minimumTeachingExperienceMonths} />
        </div>
        <label className="flex items-center gap-2 text-sm text-gray-700">
          <input type="checkbox" checked={form.higherEducationDiplomaRequired} onChange={(event) => setField("higherEducationDiplomaRequired", event.target.checked)} />
          Exigir Diplomado en Educación Superior o equivalente
        </label>
      </section>

      <section className="space-y-4 rounded-xl border border-gray-200 p-4">
        <div>
          <h3 className="font-semibold text-gray-900">Documentación solicitada</h3>
          <p className="text-sm text-gray-500">Define qué respaldos bloquearán o no la habilitación.</p>
        </div>
        <div className="space-y-3">
          {form.documentRequirements.map((item) => (
            <div key={item.code} className="grid grid-cols-1 items-center gap-3 rounded-lg bg-gray-50 p-3 md:grid-cols-[1fr_auto_9rem]">
              <span className="text-sm text-gray-800">{item.label}</span>
              <label className="flex items-center gap-2 text-sm text-gray-700">
                <input type="checkbox" checked={item.required} onChange={(event) => updateDocumentRequirement(item.code, { required: event.target.checked })} />
                Obligatorio
              </label>
              {(item.code === "ucb_resume" || item.code === "subject_plan") ? (
                <input aria-label={`Versión de ${item.label}`} maxLength={30} value={item.formatVersion} onChange={(event) => updateDocumentRequirement(item.code, { formatVersion: event.target.value })} className="rounded-lg border border-gray-200 bg-white px-3 py-2 text-sm" placeholder="Versión" />
              ) : <span />}
            </div>
          ))}
        </div>
      </section>

      <TextAreaField name="requirements" label="Observaciones y otros requisitos" value={form.requirements} error={errors.requirements} rows={4} placeholder="Registra criterios adicionales que no pertenezcan a la matriz estructurada." onChange={(value) => setField("requirements", value)} />

      <div className="flex justify-end gap-3 border-t border-gray-100 pt-5">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
        <Button type="submit" loading={saving}>{initial ? "Guardar cambios" : "Crear convocatoria"}</Button>
      </div>
    </form>
  );
}

function RequirementListField({
  name,
  label,
  values,
  draft,
  error,
  placeholder,
  onDraftChange,
  onAdd,
  onRemove,
}: {
  name: string;
  label: string;
  values: string[];
  draft: string;
  error?: string;
  placeholder: string;
  onDraftChange: (value: string) => void;
  onAdd: () => void;
  onRemove: (index: number) => void;
}) {
  const inputId = `convocatory-${name}`;
  const errorId = `${inputId}-error`;
  return (
    <div className="flex flex-col gap-1">
      <label htmlFor={inputId} className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</label>
      <div className={`rounded-xl border bg-white p-2 transition focus-within:ring-2 ${error ? "border-red-400 focus-within:ring-red-400/20" : "border-gray-200 focus-within:border-[var(--ucb-purple)] focus-within:ring-[var(--ucb-purple)]/20"}`}>
        {values.length > 0 ? (
          <ul className="mb-2 space-y-2" aria-label={`Requisitos registrados para ${label}`}>
            {values.map((value, index) => (
              <li key={`${normalizeRequirement(value)}-${index}`} className="flex items-start justify-between gap-3 rounded-lg bg-purple-50 px-3 py-2 text-sm text-purple-950">
                <span className="min-w-0 flex-1 whitespace-pre-wrap break-words">{value}</span>
                <button
                  type="button"
                  aria-label={`Eliminar requisito: ${value}`}
                  title="Eliminar requisito"
                  onClick={() => onRemove(index)}
                  className="shrink-0 rounded p-0.5 font-bold text-purple-500 hover:bg-purple-100 hover:text-red-600"
                >
                  ×
                </button>
              </li>
            ))}
          </ul>
        ) : null}
        <div className="flex items-center gap-2">
          <input
            id={inputId}
            name={name}
            maxLength={500}
            value={draft}
            placeholder={values.length === 0 ? placeholder : "Escribe otro requisito"}
            aria-invalid={Boolean(error)}
            aria-describedby={error ? errorId : undefined}
            onChange={(event) => onDraftChange(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter") {
                event.preventDefault();
                onAdd();
              }
            }}
            className="min-w-0 flex-1 border-0 bg-transparent px-2 py-1.5 text-sm text-gray-800 outline-none placeholder:text-gray-400"
          />
          <button type="button" disabled={!draft.trim()} onClick={onAdd} className="rounded-lg border border-purple-200 px-3 py-1.5 text-xs font-semibold text-[var(--ucb-purple)] hover:bg-purple-50 disabled:cursor-not-allowed disabled:opacity-40">Añadir</button>
        </div>
      </div>
      <p className="text-xs text-gray-500">Presiona Enter o “Añadir” para guardar cada alternativa por separado.</p>
      {error ? <p id={errorId} className="text-xs text-red-600">{error}</p> : null}
    </div>
  );
}

function appendRequirementDraft(values: string[], draft: string) {
  const description = draft.trim();
  return description ? [...values, description] : values;
}

function requirementDraftError(values: string[], draft: string) {
  const description = draft.trim();
  if (!description) return undefined;
  if (description.length > 500) return "Cada requisito puede tener como máximo 500 caracteres.";
  if (values.some((item) => normalizeRequirement(item) === normalizeRequirement(description))) {
    return "Este requisito ya fue añadido.";
  }
  return undefined;
}

function normalizeRequirement(value: string) {
  return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("es").trim();
}

function yearsToMonths(value: string): number {
  const years = Number(value);
  return Number.isFinite(years) ? Math.round(years * 12) : 0;
}

function CatalogSelectField({ label, name, value, error, disabled, onChange, children }: { label: string; name: string; value: string; error?: string; disabled?: boolean; onChange: (value: string) => void; children: React.ReactNode }) {
  return (
    <label className="flex flex-col gap-1" htmlFor={`convocatory-${name}`}>
      <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label} *</span>
      <select id={`convocatory-${name}`} name={name} required disabled={disabled} value={value} onChange={(event) => onChange(event.target.value)} aria-invalid={Boolean(error)} className={`rounded-lg border bg-white px-3 py-2.5 text-sm text-gray-800 outline-none disabled:bg-gray-100 ${error ? "border-red-400" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20"}`}>
        {children}
      </select>
      {error ? <span className="text-xs text-red-600">{error}</span> : null}
    </label>
  );
}

function TextAreaField({ name, label, value, error, rows, placeholder, onChange }: { name: string; label: string; value: string; error?: string; rows: number; placeholder: string; onChange: (value: string) => void }) {
  return (
    <label className="flex flex-col gap-1" htmlFor={`convocatory-${name}`}>
      <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span>
      <textarea id={`convocatory-${name}`} name={name} required maxLength={10000} aria-invalid={Boolean(error)} aria-describedby={error ? `convocatory-${name}-error` : undefined} rows={rows} value={value} onChange={(event) => onChange(event.target.value)} className={`rounded-lg border bg-white px-3 py-2.5 text-sm text-gray-800 outline-none transition focus:ring-2 ${error ? "border-red-400 focus:ring-red-400/20" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20"}`} placeholder={placeholder} />
      {error ? <span id={`convocatory-${name}-error`} className="text-xs text-red-600">{error}</span> : null}
    </label>
  );
}
