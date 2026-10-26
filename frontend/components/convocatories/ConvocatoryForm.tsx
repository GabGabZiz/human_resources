"use client";

import { useState } from "react";
import { Button, InputField } from "@/components/ui";
import { Convocatory, ConvocatoryPayload } from "@/types";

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
  deadline: "",
  unit: "",
  status: "draft",
};

export default function ConvocatoryForm({
  initial,
  onSubmit,
  onCancel,
  saving,
}: ConvocatoryFormProps) {
  const [form, setForm] = useState<ConvocatoryPayload>(
    initial
      ? {
          title: initial.title,
          description: initial.description,
          requirements: initial.requirements,
          deadline: initial.deadline,
          unit: initial.unit,
          status: initial.status,
        }
      : EMPTY_FORM,
  );
  const [errors, setErrors] = useState<FormErrors>({});

  function setField<K extends keyof ConvocatoryPayload>(
    key: K,
    value: ConvocatoryPayload[K],
  ) {
    setForm((current) => ({ ...current, [key]: value }));
    setErrors((current) => ({ ...current, [key]: undefined }));
  }

  function validate() {
    const next: FormErrors = {};
    if (!form.title.trim()) next.title = "El título es obligatorio.";
    if (!form.unit.trim()) next.unit = "La unidad es obligatoria.";
    if (!form.description.trim()) next.description = "La descripción es obligatoria.";
    if (!form.requirements.trim()) next.requirements = "Los requisitos son obligatorios.";
    if (!form.deadline) next.deadline = "La fecha límite es obligatoria.";
    setErrors(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!validate()) return;
    await onSubmit({
      ...form,
      title: form.title.trim(),
      unit: form.unit.trim(),
      description: form.description.trim(),
      requirements: form.requirements.trim(),
    });
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5" noValidate>
      <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
        <div className="md:col-span-2">
          <InputField label="Título de la convocatoria" value={form.title} onChange={(event) => setField("title", event.target.value)} error={errors.title} placeholder="Ej. Analista de Recursos Humanos" />
        </div>
        <InputField label="Unidad solicitante" value={form.unit} onChange={(event) => setField("unit", event.target.value)} error={errors.unit} placeholder="Ej. Recursos Humanos" />
        <InputField label="Fecha límite" type="date" value={form.deadline} onChange={(event) => setField("deadline", event.target.value)} error={errors.deadline} />
      </div>

      <TextAreaField label="Descripción" value={form.description} error={errors.description} rows={4} placeholder="Describe el propósito y alcance del puesto." onChange={(value) => setField("description", value)} />
      <TextAreaField label="Requisitos" value={form.requirements} error={errors.requirements} rows={5} placeholder="Incluye formación, experiencia y criterios mínimos." onChange={(value) => setField("requirements", value)} />

      <label className="flex max-w-xs flex-col gap-1">
        <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Estado inicial</span>
        <select value={form.status} onChange={(event) => setField("status", event.target.value as ConvocatoryPayload["status"])} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20">
          <option value="draft">Borrador</option>
          <option value="open">Abierta</option>
          {initial?.status === "closed" ? <option value="closed">Cerrada</option> : null}
        </select>
      </label>

      <div className="flex justify-end gap-3 border-t border-gray-100 pt-5">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
        <Button type="submit" loading={saving}>{initial ? "Guardar cambios" : "Crear convocatoria"}</Button>
      </div>
    </form>
  );
}

function TextAreaField({ label, value, error, rows, placeholder, onChange }: { label: string; value: string; error?: string; rows: number; placeholder: string; onChange: (value: string) => void }) {
  return (
    <label className="flex flex-col gap-1">
      <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span>
      <textarea rows={rows} value={value} onChange={(event) => onChange(event.target.value)} className={`rounded-lg border bg-white px-3 py-2.5 text-sm text-gray-800 outline-none transition focus:ring-2 ${error ? "border-red-400 focus:ring-red-400/20" : "border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-[var(--ucb-purple)]/20"}`} placeholder={placeholder} />
      {error ? <span className="text-xs text-red-500">{error}</span> : null}
    </label>
  );
}
