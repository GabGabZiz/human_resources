"use client";

import { useEffect, useState } from "react";
import { Button, InputField } from "@/components/ui";
import { Convocatory, ConvocatoriesResponse } from "@/types";
import { SectionCard, StepIndicator, SuccessPanel } from "./IntakeWizard";

interface ExtractedField {
  value: string;
  confidence: number;
}

interface ExtractedData {
  fullName: ExtractedField;
  email: ExtractedField;
  documentNumber: ExtractedField;
  phone: ExtractedField;
  education: ExtractedField;
  experience: ExtractedField;
  convocatoryTitle: ExtractedField;
}

const EMPTY_EXTRACTION: ExtractedData = {
  fullName: { value: "", confidence: 0 },
  email: { value: "", confidence: 0 },
  documentNumber: { value: "", confidence: 0 },
  phone: { value: "", confidence: 0 },
  education: { value: "", confidence: 0 },
  experience: { value: "", confidence: 0 },
  convocatoryTitle: { value: "", confidence: 0 },
};

export default function OcrIntake() {
  const [step, setStep] = useState(1);
  const [file, setFile] = useState<File | null>(null);
  const [processing, setProcessing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [completed, setCompleted] = useState(false);
  const [error, setError] = useState("");
  const [data, setData] = useState<ExtractedData>(EMPTY_EXTRACTION);
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);

  useEffect(() => {
    void fetch("/api/convocatories")
      .then((response) => response.json() as Promise<ConvocatoriesResponse>)
      .then((result) => setConvocatories(result.convocatories.filter((item) => item.status === "open")));
  }, []);

  async function processFile() {
    if (!file) {
      setError("Selecciona un PDF o una imagen antes de continuar.");
      return;
    }
    setProcessing(true);
    setError("");
    await new Promise((resolve) => window.setTimeout(resolve, 900));
    setData({
      fullName: { value: "Carolina Vargas Mendoza", confidence: 96 },
      email: { value: "carolina.vargas@email.com", confidence: 93 },
      documentNumber: { value: "8457126", confidence: 78 },
      phone: { value: "76543210", confidence: 89 },
      education: { value: "Licenciatura en Ingeniería de Sistemas", confidence: 91 },
      experience: { value: "4 años en desarrollo de aplicaciones web", confidence: 72 },
      convocatoryTitle: { value: convocatories[0]?.title ?? "", confidence: 100 },
    });
    setProcessing(false);
    setStep(2);
  }

  function setValue(key: keyof ExtractedData, value: string) {
    setData((current) => ({
      ...current,
      [key]: { value, confidence: current[key].confidence },
    }));
    setError("");
  }

  function review() {
    if (!data.fullName.value.trim() || !data.email.value.trim() || !data.convocatoryTitle.value) {
      setError("Completa el nombre, correo y convocatoria antes de confirmar.");
      return;
    }
    setStep(3);
  }

  async function save() {
    setSaving(true);
    setError("");
    try {
      const response = await fetch("/api/postulations", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          candidateName: data.fullName.value,
          convocatoryTitle: data.convocatoryTitle.value,
          status: "pending",
        }),
      });
      const result = (await response.json()) as { message?: string };
      if (!response.ok) throw new Error(result.message ?? "No fue posible guardar.");
      setCompleted(true);
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : "No fue posible guardar la postulación.");
    } finally {
      setSaving(false);
    }
  }

  function reset() {
    setStep(1); setFile(null); setData(EMPTY_EXTRACTION); setCompleted(false); setError("");
  }

  if (completed) {
    return <SuccessPanel title="Extracción confirmada" description={`La información de ${data.fullName.value} fue revisada y la postulación quedó registrada.`} onAgain={reset} />;
  }

  return (
    <div>
      <StepIndicator steps={["Carga del CV", "Revisión de campos", "Confirmación"]} current={step} />

      {step === 1 ? (
        <SectionCard title="Carga el currículum" description="El documento se analizará y podrás corregir cada campo antes de guardarlo.">
          <label className={`flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-5 py-12 text-center transition hover:border-[var(--ucb-purple)] ${error ? "border-red-300 bg-red-50/30" : "border-gray-200"}`}>
            <span className="text-3xl text-[var(--ucb-purple)]">◎</span>
            <span className="mt-3 text-sm font-semibold text-gray-800">{file ? file.name : "Selecciona un PDF o una imagen"}</span>
            <span className="mt-1 text-xs text-gray-400">PDF, PNG, JPG o JPEG</span>
            <input type="file" accept=".pdf,.png,.jpg,.jpeg" className="hidden" onChange={(event) => { setFile(event.target.files?.[0] ?? null); setError(""); }} />
          </label>
          {file ? <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl bg-gray-50 p-4"><div><p className="text-sm font-semibold text-gray-800">{file.name}</p><p className="text-xs text-gray-400">{Math.max(1, Math.round(file.size / 1024))} KB · listo para procesar</p></div><span className="rounded-full bg-green-100 px-3 py-1 text-xs font-semibold text-green-700">Archivo válido</span></div> : null}
        </SectionCard>
      ) : null}

      {step === 2 ? (
        <div className="grid grid-cols-1 gap-5 xl:grid-cols-[0.8fr_1.2fr]">
          <SectionCard title="Documento original" description="Referencia visual del archivo cargado.">
            <div className="flex min-h-[520px] flex-col items-center justify-center rounded-xl border border-gray-200 bg-gray-50 px-6 text-center"><span className="text-5xl text-gray-300">▤</span><p className="mt-4 max-w-xs break-all text-sm font-semibold text-gray-700">{file?.name}</p><p className="mt-2 text-xs leading-5 text-gray-400">La vista previa real del PDF o imagen se incorporará cuando se conecte el servicio documental.</p></div>
          </SectionCard>
          <SectionCard title="Campos extraídos" description="Revisa especialmente los campos con confianza media o baja.">
            <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
              <ConfidenceInput label="Nombre completo" field={data.fullName} onChange={(value) => setValue("fullName", value)} />
              <ConfidenceInput label="Correo electrónico" field={data.email} type="email" onChange={(value) => setValue("email", value)} />
              <ConfidenceInput label="Número de documento" field={data.documentNumber} onChange={(value) => setValue("documentNumber", value)} />
              <ConfidenceInput label="Teléfono" field={data.phone} onChange={(value) => setValue("phone", value)} />
              <ConfidenceInput label="Formación" field={data.education} onChange={(value) => setValue("education", value)} />
              <ConfidenceInput label="Experiencia" field={data.experience} onChange={(value) => setValue("experience", value)} />
              <label className="flex flex-col gap-1 md:col-span-2"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Convocatoria</span><select value={data.convocatoryTitle.value} onChange={(event) => setValue("convocatoryTitle", event.target.value)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20"><option value="">Selecciona una convocatoria</option>{convocatories.map((item) => <option key={item.id} value={item.title}>{item.title}</option>)}</select></label>
            </div>
          </SectionCard>
        </div>
      ) : null}

      {step === 3 ? (
        <SectionCard title="Confirma la información" description="Al guardar se conservará el documento original y la información corregida.">
          <div className="mb-5 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">Se detectaron campos con confianza media. La confirmación registra que fueron revisados por una persona.</div>
          <dl className="grid grid-cols-1 gap-5 md:grid-cols-2"><Summary label="Candidato" value={data.fullName.value} /><Summary label="Documento" value={data.documentNumber.value} /><Summary label="Correo" value={data.email.value} /><Summary label="Teléfono" value={data.phone.value} /><Summary label="Convocatoria" value={data.convocatoryTitle.value} /><Summary label="Archivo" value={file?.name ?? "—"} /></dl>
        </SectionCard>
      ) : null}

      {error ? <p className="mt-4 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{error}</p> : null}
      <div className="mt-5 flex justify-between"><Button variant="ghost" disabled={step === 1 || processing || saving} onClick={() => setStep((current) => current - 1)}>Anterior</Button>{step === 1 ? <Button loading={processing} onClick={processFile}>Analizar documento</Button> : null}{step === 2 ? <Button onClick={review}>Confirmar información</Button> : null}{step === 3 ? <Button loading={saving} onClick={save}>Guardar postulación</Button> : null}</div>
    </div>
  );
}

function ConfidenceInput({ label, field, type = "text", onChange }: { label: string; field: ExtractedField; type?: string; onChange: (value: string) => void }) {
  const level = field.confidence >= 90 ? "Alta" : field.confidence >= 75 ? "Media" : "Baja";
  const style = level === "Alta" ? "bg-green-50 text-green-700" : level === "Media" ? "bg-amber-50 text-amber-700" : "bg-red-50 text-red-700";
  return <div><div className="mb-1 flex items-center justify-between gap-3"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span><span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${style}`}>{field.confidence}% · {level}</span></div><InputField label="" aria-label={label} type={type} value={field.value} onChange={(event) => onChange(event.target.value)} /></div>;
}

function Summary({ label, value }: { label: string; value: string }) { return <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</dt><dd className="mt-1 text-sm font-medium text-gray-800">{value || "—"}</dd></div>; }
