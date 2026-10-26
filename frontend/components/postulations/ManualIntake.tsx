"use client";

import { useEffect, useState } from "react";
import { Button, InputField } from "@/components/ui";
import { Convocatory, ConvocatoriesResponse } from "@/types";
import { SectionCard, StepIndicator, SuccessPanel } from "./IntakeWizard";

interface ManualForm {
  fullName: string;
  documentNumber: string;
  email: string;
  phone: string;
  convocatoryTitle: string;
  education: string;
  experience: string;
  availability: string;
  notes: string;
}

const EMPTY_FORM: ManualForm = {
  fullName: "",
  documentNumber: "",
  email: "",
  phone: "",
  convocatoryTitle: "",
  education: "",
  experience: "",
  availability: "",
  notes: "",
};

export default function ManualIntake() {
  const [step, setStep] = useState(1);
  const [form, setForm] = useState(EMPTY_FORM);
  const [cv, setCv] = useState<File | null>(null);
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState("");
  const [completed, setCompleted] = useState(false);

  useEffect(() => {
    void fetch("/api/convocatories")
      .then((response) => response.json() as Promise<ConvocatoriesResponse>)
      .then((data) =>
        setConvocatories(data.convocatories.filter((item) => item.status === "open")),
      );
  }, []);

  function setField(key: keyof ManualForm, value: string) {
    setForm((current) => ({ ...current, [key]: value }));
    setErrors((current) => ({ ...current, [key]: "" }));
  }

  function validateStep() {
    const next: Record<string, string> = {};
    if (step === 1) {
      if (!form.fullName.trim()) next.fullName = "El nombre es obligatorio.";
      if (!form.documentNumber.trim()) next.documentNumber = "El documento es obligatorio.";
      if (!form.email.trim()) next.email = "El correo es obligatorio.";
      else if (!/^\S+@\S+\.\S+$/.test(form.email)) next.email = "Ingresa un correo válido.";
      if (!form.convocatoryTitle) next.convocatoryTitle = "Selecciona una convocatoria.";
    }
    if (step === 2) {
      if (!form.education.trim()) next.education = "Resume la formación principal.";
      if (!form.experience.trim()) next.experience = "Resume la experiencia principal.";
      if (!form.availability) next.availability = "Selecciona la disponibilidad.";
      if (!cv) next.cv = "Adjunta el CV del candidato.";
    }
    setErrors(next);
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
          candidateName: form.fullName,
          convocatoryTitle: form.convocatoryTitle,
          status: "pending",
        }),
      });
      const data = (await response.json()) as { message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible guardar.");
      setCompleted(true);
    } catch (error) {
      setSaveError(error instanceof Error ? error.message : "No fue posible guardar la postulación.");
    } finally {
      setSaving(false);
    }
  }

  function reset() {
    setForm(EMPTY_FORM);
    setCv(null);
    setStep(1);
    setErrors({});
    setCompleted(false);
  }

  if (completed) {
    return <SuccessPanel title="Postulación registrada" description={`${form.fullName} fue registrado en ${form.convocatoryTitle} con estado Recepción.`} onAgain={reset} />;
  }

  return (
    <div>
      <StepIndicator steps={["Datos principales", "Perfil y documentos", "Confirmación"]} current={step} />

      {step === 1 ? (
        <SectionCard title="Datos principales" description="Identifica al candidato y la convocatoria a la que postula.">
          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <div className="md:col-span-2"><InputField label="Nombre completo" value={form.fullName} onChange={(event) => setField("fullName", event.target.value)} error={errors.fullName} /></div>
            <InputField label="Número de documento" value={form.documentNumber} onChange={(event) => setField("documentNumber", event.target.value)} error={errors.documentNumber} />
            <InputField label="Correo electrónico" type="email" value={form.email} onChange={(event) => setField("email", event.target.value)} error={errors.email} />
            <InputField label="Teléfono" value={form.phone} onChange={(event) => setField("phone", event.target.value)} />
            <SelectField label="Convocatoria" value={form.convocatoryTitle} error={errors.convocatoryTitle} onChange={(value) => setField("convocatoryTitle", value)}>
              <option value="">Selecciona una convocatoria</option>
              {convocatories.map((item) => <option key={item.id} value={item.title}>{item.title}</option>)}
            </SelectField>
          </div>
        </SectionCard>
      ) : null}

      {step === 2 ? (
        <div className="space-y-5">
          <SectionCard title="Formación y experiencia" description="Registra un resumen verificable; luego podrá completarse desde el perfil.">
            <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
              <TextArea label="Formación principal" value={form.education} error={errors.education} onChange={(value) => setField("education", value)} />
              <TextArea label="Experiencia relevante" value={form.experience} error={errors.experience} onChange={(value) => setField("experience", value)} />
              <SelectField label="Disponibilidad" value={form.availability} error={errors.availability} onChange={(value) => setField("availability", value)}>
                <option value="">Selecciona una opción</option><option value="immediate">Inmediata</option><option value="15-days">En 15 días</option><option value="30-days">En 30 días</option>
              </SelectField>
              <TextArea label="Observaciones" value={form.notes} onChange={(value) => setField("notes", value)} />
            </div>
          </SectionCard>
          <SectionCard title="Currículum" description="Formatos admitidos para este prototipo: PDF, DOC y DOCX.">
            <label className={`flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-5 py-9 text-center transition hover:border-[var(--ucb-purple)] ${errors.cv ? "border-red-300 bg-red-50/40" : "border-gray-200"}`}>
              <span className="text-2xl text-[var(--ucb-purple)]">⇧</span>
              <span className="mt-2 text-sm font-semibold text-gray-700">{cv ? cv.name : "Seleccionar currículum"}</span>
              <span className="mt-1 text-xs text-gray-400">Máximo recomendado: 10 MB</span>
              <input type="file" accept=".pdf,.doc,.docx" className="hidden" onChange={(event) => { setCv(event.target.files?.[0] ?? null); setErrors((current) => ({ ...current, cv: "" })); }} />
            </label>
            {errors.cv ? <p className="mt-2 text-xs text-red-500">{errors.cv}</p> : null}
          </SectionCard>
        </div>
      ) : null}

      {step === 3 ? (
        <SectionCard title="Confirma la postulación" description="Revisa la información antes de crear el registro.">
          <dl className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <Summary label="Candidato" value={form.fullName} /><Summary label="Documento" value={form.documentNumber} /><Summary label="Correo" value={form.email} /><Summary label="Convocatoria" value={form.convocatoryTitle} /><Summary label="Disponibilidad" value={form.availability} /><Summary label="Currículum" value={cv?.name ?? "No adjuntado"} />
          </dl>
          {saveError ? <p className="mt-5 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{saveError}</p> : null}
        </SectionCard>
      ) : null}

      <div className="mt-5 flex justify-between">
        <Button variant="ghost" disabled={step === 1 || saving} onClick={() => setStep((current) => current - 1)}>Anterior</Button>
        {step < 3 ? <Button onClick={nextStep}>Continuar</Button> : <Button loading={saving} onClick={save}>Registrar postulación</Button>}
      </div>
    </div>
  );
}

function SelectField({ label, value, error, onChange, children }: { label: string; value: string; error?: string; onChange: (value: string) => void; children: React.ReactNode }) {
  return <label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span><select value={value} onChange={(event) => onChange(event.target.value)} className={`rounded-lg border bg-white px-3 py-2.5 text-sm outline-none focus:ring-2 ${error ? "border-red-400 focus:ring-red-400/20" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20"}`}>{children}</select>{error ? <span className="text-xs text-red-500">{error}</span> : null}</label>;
}

function TextArea({ label, value, error, onChange }: { label: string; value: string; error?: string; onChange: (value: string) => void }) {
  return <label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span><textarea rows={4} value={value} onChange={(event) => onChange(event.target.value)} className={`rounded-lg border px-3 py-2.5 text-sm outline-none focus:ring-2 ${error ? "border-red-400 focus:ring-red-400/20" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20"}`} />{error ? <span className="text-xs text-red-500">{error}</span> : null}</label>;
}

function Summary({ label, value }: { label: string; value: string }) {
  return <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</dt><dd className="mt-1 text-sm font-medium text-gray-800">{value || "—"}</dd></div>;
}
