"use client";

import { useEffect, useMemo, useState } from "react";
import { Button, Modal, TextareaField } from "@/components/ui";
import { getPresentDateLimit } from "@/lib/dates";
import { formatPlaceCountry, parsePlaceCountry } from "@/lib/locations";
import {
  OcrResumePreview,
  ResumeImportPreview,
  ResumeImportRecord,
  ResumeImportValue,
} from "@/lib/backend/resume-import";
import {
  Candidate,
  CandidateResume,
  CandidatesResponse,
  Convocatory,
  ConvocatoriesResponse,
  Postulation,
  PostulationsResponse,
} from "@/types";

const MAX_PDF_SIZE = 10 * 1024 * 1024;
const MAX_OCR_IMAGE_SIZE = 10 * 1024 * 1024;
const MAX_OCR_TOTAL_SIZE = 40 * 1024 * 1024;
const MAX_OCR_IMAGES = 10;

type EntryMode = "pdf" | "ocr" | "manual";

const OCR_SECTIONS = [
  { key: "personal", label: "Datos del candidato" },
  { key: "academic", label: "Formación académica" },
  { key: "languages", label: "Idiomas" },
  { key: "professional", label: "Experiencia profesional" },
  { key: "teaching", label: "Experiencia docente" },
  { key: "courses", label: "Formación complementaria y cursos" },
  { key: "publications", label: "Publicaciones" },
  { key: "audit", label: "Actividades de auditoría o consultoría" },
  { key: "distinctions", label: "Distinciones" },
  { key: "affiliations", label: "Afiliaciones" },
  { key: "references", label: "Referencias laborales" },
  { key: "relatives", label: "Familiares en la institución" },
] as const;

interface UploadResumeModalProps {
  open: boolean;
  onClose: () => void;
  onUploaded: (
    resume: CandidateResume,
    createdCandidate: boolean,
    manualEntry: boolean,
    postulation: Postulation | null,
  ) => Promise<void>;
  defaultMode?: "existing" | "new";
  fixedCandidateId?: string;
}

interface FieldDefinition {
  key: string;
  label: string;
  type?: "text" | "date" | "email" | "number";
}

type SectionKey = Exclude<keyof ResumeImportPreview, "personal" | "warnings">;

interface SectionDefinition {
  key: SectionKey;
  title: string;
  singleton?: boolean;
  fields: FieldDefinition[];
  requiredKeys?: string[];
}

const PERSONAL_FIELDS: FieldDefinition[] = [
  { key: "names", label: "Nombres" },
  { key: "firstLastName", label: "Primer apellido" },
  { key: "secondLastName", label: "Segundo apellido" },
  { key: "marriedLastName", label: "Apellido de casada/o" },
  { key: "documentType", label: "Tipo de documento" },
  { key: "documentNumber", label: "Número de documento" },
  { key: "documentIssuedIn", label: "Expedido en" },
  { key: "birthdate", label: "Fecha de nacimiento", type: "date" },
  { key: "gender", label: "Género" },
  { key: "maritalStatus", label: "Estado civil" },
  { key: "birthPlace", label: "Lugar de nacimiento" },
  { key: "nationality", label: "Nacionalidad" },
  { key: "email", label: "Correo", type: "email" },
  { key: "cellphone", label: "Celular" },
  { key: "homeTelephone", label: "Teléfono de domicilio" },
  { key: "address", label: "Dirección" },
  { key: "zone", label: "Zona" },
  { key: "pensionFund", label: "Fondo de pensiones" },
];

const SECTIONS: SectionDefinition[] = [
  { key: "academicGrades", title: "Formación académica", fields: fields(["title", "Título"], ["institution", "Institución"], ["grade", "Grado"], ["date", "Fecha", "date"]), requiredKeys: ["title", "institution", "grade", "date"] },
  { key: "languages", title: "Idiomas", fields: fields(["name", "Idioma"], ["reading", "Lectura"], ["writing", "Escritura"], ["speaking", "Conversación"]), requiredKeys: ["name", "reading", "writing", "speaking"] },
  { key: "currentJob", title: "Empleo actual", singleton: true, fields: fields(["employer", "Empleador"], ["position", "Cargo"], ["phone", "Teléfono"], ["address", "Dirección"], ["incorporationDate", "Fecha de ingreso", "date"]), requiredKeys: ["employer", "position", "incorporationDate"] },
  { key: "professionalExperiences", title: "Experiencia profesional", fields: fields(["workPlace", "Institución o empresa"], ["position", "Cargo"], ["startDate", "Desde", "date"], ["endDate", "Hasta", "date"], ["professionalStartDate", "Inicio profesional", "date"]), requiredKeys: ["workPlace", "position", "startDate"] },
  { key: "teachingExperiences", title: "Experiencia docente", fields: fields(["subject", "Materia"], ["university", "Universidad"], ["startDate", "Desde", "date"], ["endDate", "Hasta", "date"], ["teachingStartDate", "Inicio docencia", "date"], ["ucbTeachingStartDate", "Inicio docencia UCB", "date"]), requiredKeys: ["subject", "university", "startDate"] },
  { key: "courses", title: "Cursos dictados", fields: fields(["title", "Curso"], ["institution", "Institución"], ["placeCountry", "Lugar/País"]), requiredKeys: ["title", "institution"] },
  { key: "publications", title: "Publicaciones", fields: fields(["type", "Tipo"], ["title", "Título"], ["place", "Lugar"], ["date", "Fecha", "date"]), requiredKeys: ["type", "title", "date"] },
  { key: "auditActivities", title: "Actividades de auditoría", fields: fields(["type", "Tipo"], ["title", "Actividad"], ["organization", "Organización"], ["date", "Fecha", "date"]), requiredKeys: ["type", "title", "organization", "date"] },
  { key: "distinctions", title: "Distinciones", fields: fields(["type", "Tipo"], ["distinctionClass", "Clase"], ["organization", "Organización"], ["place", "Lugar"], ["date", "Fecha", "date"]), requiredKeys: ["type", "distinctionClass", "organization", "date"] },
  { key: "affiliations", title: "Afiliaciones", fields: fields(["institution", "Institución"], ["condition", "Condición"], ["date", "Fecha", "date"]), requiredKeys: ["institution", "condition", "date"] },
  { key: "workReferences", title: "Referencias laborales", fields: fields(["fullName", "Nombre completo"], ["position", "Cargo"], ["institution", "Institución"], ["relationship", "Relación"], ["phone", "Teléfono"], ["email", "Correo", "email"]), requiredKeys: ["fullName"] },
  { key: "relatives", title: "Familiares en la institución", fields: fields(["fullName", "Nombre completo"], ["position", "Cargo"], ["entryYear", "Año de ingreso", "number"]), requiredKeys: ["fullName"] },
];

export default function UploadResumeModal({
  open,
  onClose,
  onUploaded,
  defaultMode = "existing",
  fixedCandidateId,
}: UploadResumeModalProps) {
  const [mode, setMode] = useState<"existing" | "new">(fixedCandidateId ? "existing" : defaultMode);
  const [entryMode, setEntryMode] = useState<EntryMode>("pdf");
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [candidateId, setCandidateId] = useState(fixedCandidateId ?? "");
  const [selectedCandidate, setSelectedCandidate] = useState<Candidate | null>(null);
  const [candidateSearch, setCandidateSearch] = useState("");
  const [candidatePickerOpen, setCandidatePickerOpen] = useState(false);
  const [candidateError, setCandidateError] = useState("");
  const [date, setDate] = useState(() => getPresentDateLimit());
  const [convocatories, setConvocatories] = useState<Convocatory[]>([]);
  const [existingPostulations, setExistingPostulations] = useState<Postulation[]>([]);
  const [callId, setCallId] = useState("");
  const [loadingConvocatories, setLoadingConvocatories] = useState(false);
  const [convocatoryError, setConvocatoryError] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [ocrFiles, setOcrFiles] = useState<File[]>([]);
  const [ocrSections, setOcrSections] = useState<string[]>(OCR_SECTIONS.map((section) => section.key));
  const [ocrResult, setOcrResult] = useState<OcrResumePreview | null>(null);
  const [dataReviewed, setDataReviewed] = useState(false);
  const [preview, setPreview] = useState<ResumeImportPreview | null>(null);
  const [saving, setSaving] = useState(false);
  const [savedResume, setSavedResume] = useState<CandidateResume | null>(null);
  const [loadingCandidates, setLoadingCandidates] = useState(false);
  const [error, setError] = useState("");

  const extractedRecords = useMemo(() => preview ? countRecords(preview) : 0, [preview]);
  const occupiedCallIds = useMemo(() => {
    if (mode === "new" || !candidateId) return new Set<string>();
    return new Set(
      existingPostulations
        .filter((postulation) => postulation.candidateId === candidateId)
        .map((postulation) => postulation.callId),
    );
  }, [candidateId, existingPostulations, mode]);
  const selectedCall = useMemo(
    () => convocatories.find((convocatory) => convocatory.id === callId) ?? null,
    [callId, convocatories],
  );

  useEffect(() => {
    if (!open) return;
    const controller = new AbortController();
    setLoadingConvocatories(true);
    setConvocatoryError("");
    void Promise.all([
      fetch("/api/convocatories", { cache: "no-store", signal: controller.signal }),
      fetch("/api/postulations?size=1000", { cache: "no-store", signal: controller.signal }),
    ]).then(async ([callResponse, postulationResponse]) => {
      const callData = (await callResponse.json()) as ConvocatoriesResponse & { message?: string };
      if (!callResponse.ok) throw new Error(callData.message ?? "No fue posible cargar las convocatorias.");
      setConvocatories(callData.convocatories.filter((convocatory) => convocatory.status === "open"));

      const postulationData = (await postulationResponse.json()) as PostulationsResponse & { message?: string };
      if (postulationResponse.ok) setExistingPostulations(postulationData.postulations);
    }).catch((loadError) => {
      if (loadError instanceof DOMException && loadError.name === "AbortError") return;
      setConvocatoryError(loadError instanceof Error ? loadError.message : "No fue posible cargar las convocatorias.");
    }).finally(() => {
      if (!controller.signal.aborted) setLoadingConvocatories(false);
    });
    return () => controller.abort();
  }, [open]);

  useEffect(() => {
    if (callId && occupiedCallIds.has(callId)) setCallId("");
  }, [callId, occupiedCallIds]);

  useEffect(() => {
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      if (mode !== "existing") return;
      setLoadingCandidates(true);
      setCandidateError("");
      try {
        const target = fixedCandidateId
          ? `/api/candidates/${encodeURIComponent(fixedCandidateId)}`
          : `/api/candidates?${new URLSearchParams({
              size: "20",
              sort: "names,asc",
              ...(candidateSearch.trim() ? { q: candidateSearch.trim() } : {}),
            }).toString()}`;
        const response = await fetch(target, { cache: "no-store", signal: controller.signal });
        const data = (await response.json()) as (CandidatesResponse & { message?: string }) | { candidate?: Candidate; message?: string };
        if (!response.ok) throw new Error(data.message ?? "No fue posible buscar candidatos.");
        if ("candidate" in data && data.candidate) {
          setCandidates([data.candidate]);
          setSelectedCandidate(data.candidate);
          setCandidateId(data.candidate.id);
        } else if ("candidates" in data) {
          setCandidates(data.candidates);
        }
      } catch (loadError) {
        if (loadError instanceof DOMException && loadError.name === "AbortError") return;
        setCandidateError(loadError instanceof Error ? loadError.message : "No fue posible buscar candidatos.");
      } finally {
        if (!controller.signal.aborted) setLoadingCandidates(false);
      }
    }, fixedCandidateId ? 0 : 250);
    return () => { window.clearTimeout(timer); controller.abort(); };
  }, [candidateSearch, fixedCandidateId, mode]);

  function chooseFile(nextFile: File | null) {
    setError("");
    setPreview(null);
    setDataReviewed(false);
    if (!nextFile) { setFile(null); return; }
    if (
      !nextFile.name.toLowerCase().endsWith(".pdf")
      || (nextFile.type !== "" && nextFile.type !== "application/pdf")
    ) {
      setFile(null); setError("Solo se permiten archivos PDF."); return;
    }
    if (nextFile.size > MAX_PDF_SIZE) {
      setFile(null); setError("El PDF no puede superar los 10 MB."); return;
    }
    setFile(nextFile);
  }

  function chooseOcrFiles(nextFiles: File[]) {
    setError("");
    setPreview(null);
    setOcrResult(null);
    setDataReviewed(false);
    if (nextFiles.length === 0) { setOcrFiles([]); return; }
    if (nextFiles.length > MAX_OCR_IMAGES) {
      setOcrFiles([]); setError(`Solo puedes seleccionar hasta ${MAX_OCR_IMAGES} fotografías.`); return;
    }
    if (nextFiles.some((image) => !/\.(jpe?g|png)$/i.test(image.name) || (image.type !== "" && !["image/jpeg", "image/png"].includes(image.type)))) {
      setOcrFiles([]); setError("Solo se permiten imágenes JPG, JPEG o PNG."); return;
    }
    if (nextFiles.some((image) => image.size === 0 || image.size > MAX_OCR_IMAGE_SIZE)) {
      setOcrFiles([]); setError("Cada fotografía debe ocupar como máximo 10 MB."); return;
    }
    if (nextFiles.reduce((total, image) => total + image.size, 0) > MAX_OCR_TOTAL_SIZE) {
      setOcrFiles([]); setError("Las fotografías no pueden superar 40 MB en total."); return;
    }
    setOcrFiles(nextFiles);
  }

  function toggleOcrSection(section: string) {
    setOcrSections((current) => current.includes(section)
      ? current.filter((value) => value !== section)
      : [...current, section]);
  }

  async function analyze(event: React.FormEvent) {
    event.preventDefault();
    if (mode === "existing" && !candidateId) { setError("Selecciona el candidato."); return; }
    if (entryMode === "manual") {
      if (mode === "existing" && !selectedCandidate) {
        setError("Espera a que termine de cargar el candidato seleccionado.");
        return;
      }
      setError("");
      setDataReviewed(false);
      setPreview(createManualPreview(mode === "existing" ? selectedCandidate : null));
      return;
    }
    if (entryMode === "ocr") {
      if (ocrFiles.length === 0) { setError("Selecciona al menos una fotografía del currículum."); return; }
      if (ocrSections.length === 0) { setError("Selecciona al menos un área para extraer."); return; }
      setSaving(true); setError(""); setDataReviewed(false);
      try {
        const body = new FormData();
        ocrFiles.forEach((image) => body.append("files", image));
        ocrSections.forEach((section) => body.append("sections", section));
        const response = await fetch("/api/resumes/ocr/preview", { method: "POST", body });
        const data = (await response.json()) as { result?: OcrResumePreview; message?: string };
        if (!response.ok || !data.result) throw new Error(data.message ?? "No fue posible procesar las fotografías con OCR.");
        setOcrResult(data.result);
        setPreview(data.result.preview);
      } catch (analysisError) {
        setError(analysisError instanceof Error ? analysisError.message : "No fue posible procesar las fotografías con OCR.");
      } finally {
        setSaving(false);
      }
      return;
    }
    if (!file) { setError("Selecciona el archivo PDF."); return; }
    setSaving(true); setError("");
    setDataReviewed(false);
    try {
      const body = new FormData();
      body.set("file", file);
      const response = await fetch("/api/resumes/preview", { method: "POST", body });
      const data = (await response.json()) as { preview?: ResumeImportPreview; message?: string };
      if (!response.ok || !data.preview) throw new Error(data.message ?? "No fue posible analizar la hoja de vida.");
      setPreview(data.preview);
    } catch (analysisError) {
      setError(analysisError instanceof Error ? analysisError.message : "No fue posible analizar la hoja de vida.");
    } finally {
      setSaving(false);
    }
  }

  async function confirmImport() {
    if (!preview || (entryMode === "pdf" && !file) || (entryMode === "ocr" && ocrFiles.length === 0)) return;
    const validation = validatePreview(preview, mode, entryMode);
    if (validation) { setError(validation); return; }
    if (!dataReviewed) {
      setError("Confirma que revisaste todos los datos de la hoja de vida antes de guardarla.");
      return;
    }
    setSaving(true); setError("");
    let importedResume = savedResume;
    try {
      if (!importedResume) {
        const body = new FormData();
        body.set("createCandidate", String(mode === "new"));
        body.set("manualEntry", String(entryMode === "manual"));
        body.set("reviewConfirmed", String(dataReviewed));
        if (mode === "existing") body.set("candidateId", candidateId);
        body.set("date", date);
        body.set("reviewedData", JSON.stringify(preparePreviewForSubmission(preview)));
        if (file && entryMode === "pdf") body.set("file", file);
        if (entryMode === "ocr") ocrFiles.forEach((image) => body.append("files", image));
        const response = await fetch(entryMode === "ocr" ? "/api/resumes/ocr/upload" : "/api/resumes/upload", { method: "POST", body });
        const data = (await response.json()) as { resume?: CandidateResume; message?: string };
        if (!response.ok || !data.resume) throw new Error(data.message ?? "No fue posible importar la hoja de vida.");
        importedResume = data.resume;
        setSavedResume(data.resume);
      }

      let postulation: Postulation | null = null;
      if (callId) {
        const postulationResponse = await fetch("/api/postulations", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            callId,
            resumeId: importedResume.id,
            receptionDate: date,
          }),
        });
        const postulationData = (await postulationResponse.json()) as { postulation?: Postulation; message?: string };
        if (!postulationResponse.ok || !postulationData.postulation) {
          throw new Error(postulationData.message ?? "No fue posible crear la postulación.");
        }
        postulation = postulationData.postulation;
      }
      await onUploaded(importedResume, mode === "new", entryMode === "manual", postulation);
    } catch (uploadError) {
      const message = uploadError instanceof Error ? uploadError.message : "No fue posible completar la importación.";
      setError(importedResume && callId
        ? `La hoja de vida se guardó correctamente, pero la postulación no pudo crearse: ${message} Puedes reintentar sin volver a importar el archivo.`
        : message);
    } finally {
      setSaving(false);
    }
  }

  function updatePersonal(field: string, value: ResumeImportValue) {
    setPreview((current) => current ? {
      ...current,
      personal: { ...(current.personal ?? {}), [field]: value },
    } : current);
  }

  function updateSection(section: SectionDefinition, index: number, field: string, value: ResumeImportValue) {
    setPreview((current) => {
      if (!current) return current;
      const rows = sectionRows(current, section);
      const updated = rows.map((row, rowIndex) => rowIndex === index ? { ...row, [field]: value } : row);
      return withSectionRows(current, section, updated);
    });
  }

  function addSectionRow(section: SectionDefinition) {
    setPreview((current) => {
      if (!current) return current;
      const empty = Object.fromEntries(section.fields.map((field) => [field.key, null]));
      return withSectionRows(current, section, [...sectionRows(current, section), empty]);
    });
  }

  function removeSectionRow(section: SectionDefinition, index: number) {
    setPreview((current) => current
      ? withSectionRows(current, section, sectionRows(current, section).filter((_, rowIndex) => rowIndex !== index))
      : current);
  }

  const reviewing = preview !== null;
  return (
    <Modal
      open={open}
      title={reviewing ? "Revisar datos extraídos" : "Importar hoja de vida UCB"}
      description={reviewing
        ? "Corrige los campos transcritos antes de confirmar. Nada se ha guardado todavía."
        : "Importa un PDF, procesa fotografías con OCR o completa la hoja de vida manualmente."}
      onClose={() => !saving && onClose()}
      size={reviewing ? "2xl" : "lg"}
    >
      {!reviewing ? (
        <form onSubmit={(event) => void analyze(event)} className="space-y-5">
          {!fixedCandidateId ? <fieldset>
            <legend className="mb-2 text-xs font-semibold uppercase tracking-wide text-gray-600">Destino de la importación</legend>
            <div className="grid gap-3 sm:grid-cols-2">
              <ModeOption checked={mode === "existing"} title="Candidato existente" description="Crea una nueva versión de su hoja de vida." onChange={() => setMode("existing")} />
              <ModeOption checked={mode === "new"} title="Crear candidato desde el CV" description="Extrae sus datos personales y registra su primera versión." onChange={() => { setMode("new"); setCandidateId(""); setSelectedCandidate(null); setCandidateSearch(""); }} />
            </div>
          </fieldset> : null}

          <fieldset>
            <legend className="mb-2 text-xs font-semibold uppercase tracking-wide text-gray-600">Forma de registro</legend>
            <div className="grid gap-3 sm:grid-cols-3">
              <ModeOption name="resume-entry-mode" checked={entryMode === "pdf"} title="Importar PDF UCB" description="Extrae automáticamente los datos de los formatos institucionales V.23 y V.24." onChange={() => { setEntryMode("pdf"); setPreview(null); setDataReviewed(false); setError(""); }} />
              <ModeOption name="resume-entry-mode" checked={entryMode === "ocr"} title="Fotos con OCR" description="Reconoce texto en fotografías o escaneos y permite revisarlo por áreas." onChange={() => { setEntryMode("ocr"); setPreview(null); setOcrResult(null); setDataReviewed(false); setError(""); }} />
              <ModeOption name="resume-entry-mode" checked={entryMode === "manual"} title="Llenar manualmente" description="Registra cada campo y sección sin adjuntar un PDF." onChange={() => { setEntryMode("manual"); setPreview(null); setDataReviewed(false); setError(""); }} />
            </div>
          </fieldset>

          {mode === "existing" ? (
            fixedCandidateId ? (
              <div className="rounded-xl border border-purple-100 bg-purple-50 px-4 py-3 text-sm text-purple-900">
                Se creará una nueva versión para <strong>{selectedCandidate?.name ?? "el candidato seleccionado"}</strong> después de revisar la extracción.
              </div>
            ) : <CandidateCombobox
              search={candidateSearch}
              selected={selectedCandidate}
              results={candidates}
              loading={loadingCandidates}
              open={candidatePickerOpen}
              error={candidateError}
              onOpenChange={setCandidatePickerOpen}
              onSearchChange={(value) => {
                setCandidateSearch(value);
                setSelectedCandidate(null);
                setCandidateId("");
                setCandidatePickerOpen(true);
              }}
              onSelect={(candidate) => {
                setSelectedCandidate(candidate);
                setCandidateId(candidate.id);
                setCandidateSearch(candidate.name);
                setCandidatePickerOpen(false);
                setCandidateError("");
              }}
            />
          ) : (
            <div className="rounded-xl border border-blue-100 bg-blue-50 px-4 py-3 text-sm leading-6 text-blue-800">
              El candidato solo se creará después de que revises y confirmes los datos personales extraídos.
            </div>
          )}

          <LabeledInput label="Fecha" required type="date" max={getPresentDateLimit()} value={date} onChange={setDate} />
          <label className="flex flex-col gap-1">
            <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Convocatoria para postulación</span>
            <select
              value={callId}
              disabled={loadingConvocatories}
              onChange={(event) => { setCallId(event.target.value); setError(""); }}
              className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-purple-100 disabled:bg-gray-50 disabled:text-gray-400"
            >
              <option value="">{loadingConvocatories ? "Cargando convocatorias..." : "Solo guardar la hoja de vida"}</option>
              {convocatories.map((convocatory) => {
                const occupied = occupiedCallIds.has(convocatory.id);
                return <option key={convocatory.id} value={convocatory.id} disabled={occupied}>{convocatory.title}{occupied ? " · ya tiene postulación" : ""}</option>;
              })}
            </select>
            <span className={`text-xs ${convocatoryError ? "text-red-600" : "text-gray-500"}`}>
              {convocatoryError
                ? convocatoryError
                : convocatories.length === 0 && !loadingConvocatories
                  ? "No hay convocatorias abiertas. La hoja de vida puede guardarse sin crear una postulación."
                  : "Opcional. Si seleccionas una convocatoria abierta, se creará la postulación con esta hoja de vida."}
            </span>
          </label>
          {entryMode === "pdf" ? (
            <>
              <label className={`flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-5 py-8 text-center ${error ? "border-red-300 bg-red-50/40" : "border-gray-200 hover:border-[var(--ucb-purple)]"}`}>
                <span className="text-2xl text-[var(--ucb-purple)]">⇧</span>
                <span className="mt-2 text-sm font-semibold text-gray-700">{file ? file.name : "Seleccionar formulario UCB en PDF"}</span>
                <span className="mt-1 text-xs text-gray-400">PDF UCB V.23 o V.24 · máximo 10 MB</span>
                <input type="file" required accept="application/pdf,.pdf" className="hidden" onChange={(event) => chooseFile(event.target.files?.[0] ?? null)} />
              </label>
              {file ? <p className="text-xs text-gray-500">Tamaño: {formatBytes(file.size)}</p> : null}
            </>
          ) : entryMode === "ocr" ? (
            <OcrImageSelector
              files={ocrFiles}
              sections={ocrSections}
              error={Boolean(error)}
              onFilesChange={chooseOcrFiles}
              onToggleSection={toggleOcrSection}
            />
          ) : (
            <div className="rounded-xl border border-blue-100 bg-blue-50 px-4 py-3 text-sm leading-6 text-blue-800">
              Podrás completar los datos personales y añadir uno por uno los registros de formación, experiencia, idiomas, publicaciones y las demás secciones de la hoja de vida.
            </div>
          )}
          {error ? <ErrorMessage text={error} /> : null}
          <div className="flex justify-end gap-3 border-t border-gray-100 pt-4">
            <Button type="button" variant="ghost" disabled={saving} onClick={onClose}>Cancelar</Button>
            <Button type="submit" loading={saving} disabled={(entryMode === "pdf" && !file) || (entryMode === "ocr" && (ocrFiles.length === 0 || ocrSections.length === 0)) || (mode === "existing" && (!candidateId || loadingCandidates || (entryMode === "manual" && !selectedCandidate)))}>{entryMode === "pdf" ? "Analizar PDF" : entryMode === "ocr" ? "Extraer datos con OCR" : "Continuar al formulario"}</Button>
          </div>
        </form>
      ) : (
        <div className="space-y-5">
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <ReviewMetric label="Origen" value={entryMode === "pdf" ? file?.name ?? "PDF UCB" : entryMode === "ocr" ? `${ocrFiles.length} fotos con OCR` : "Registro manual"} />
            <ReviewMetric label="Registros extraídos" value={String(extractedRecords)} />
            <ReviewMetric label={entryMode === "ocr" ? (ocrResult?.templateAssisted ? "Confianza de estructura" : "Confianza OCR") : "Destino"} value={entryMode === "ocr" ? `${ocrResult?.overallConfidence ?? 0}%` : mode === "new" ? "Nuevo candidato" : selectedCandidate?.name ?? "Candidato existente"} />
            <ReviewMetric label="Postulación" value={selectedCall?.title ?? "No crear postulación"} />
          </div>

          {entryMode === "ocr" && ocrResult ? <OcrSourcePanel files={ocrFiles} result={ocrResult} /> : null}

          {entryMode === "manual" ? (
            <p className="rounded-xl border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-800">Completa las secciones necesarias. Puedes añadir o descartar registros antes de guardar.</p>
          ) : preview.warnings.length ? (
            <section className="rounded-xl border border-amber-200 bg-amber-50 p-4">
              <h3 className="text-sm font-bold text-amber-900">Advertencias de extracción</h3>
              <ul className="mt-2 space-y-1 text-sm text-amber-800">{preview.warnings.map((warning, index) => <li key={`${warning}-${index}`}>• {warning}</li>)}</ul>
            </section>
          ) : (
            <p className="rounded-xl border border-green-100 bg-green-50 px-4 py-3 text-sm text-green-800">La extracción terminó sin advertencias. Revisa igualmente los campos antes de confirmar.</p>
          )}

          <section className="rounded-xl border border-gray-200 p-4">
            <h3 className="font-bold text-gray-900">Datos personales</h3>
            <p className="mt-1 text-xs text-gray-500">Los campos marcados con * son necesarios al crear un candidato.</p>
            <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {PERSONAL_FIELDS.map((field) => (
                <ReviewInput
                  key={field.key}
                  field={field}
                  value={preview.personal?.[field.key] ?? null}
                  required={mode === "new" && ["names", "firstLastName", "documentType", "documentNumber", "birthdate"].includes(field.key)}
                  confidence={entryMode === "ocr" ? ocrResult?.fieldConfidences[`personal.${field.key}`] : undefined}
                  onChange={(value) => updatePersonal(field.key, value)}
                />
              ))}
            </div>
          </section>

          <div className="space-y-3">
            {SECTIONS.map((section) => {
              const rows = sectionRows(preview, section);
              return (
                <details key={section.key} className="rounded-xl border border-gray-200 bg-white" open={section.key === "academicGrades" || section.key === "professionalExperiences"}>
                  <summary className="cursor-pointer list-none px-4 py-3 font-semibold text-gray-800">
                    <span className="flex items-center justify-between"><span>{section.title}</span><span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs text-gray-500">{rows.length}</span></span>
                  </summary>
                  <div className="space-y-3 border-t border-gray-100 p-4">
                    {rows.map((row, index) => (
                      <div key={`${section.key}-${index}`} className="rounded-xl bg-gray-50 p-4">
                        <div className="mb-3 flex items-center justify-between"><span className="text-xs font-bold uppercase tracking-wide text-gray-400">Registro {index + 1}</span><button type="button" className="text-xs font-semibold text-red-600 hover:underline" onClick={() => removeSectionRow(section, index)}>Descartar</button></div>
                        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
                          {section.fields.map((field) => <ReviewInput key={field.key} field={field} value={reviewFieldValue(section, row, field)} required={section.requiredKeys?.includes(field.key)} confidence={entryMode === "ocr" ? ocrResult?.fieldConfidences[`${section.key}.${index}.${field.key}`] : undefined} onChange={(value) => updateSection(section, index, field.key, value)} />)}
                        </div>
                      </div>
                    ))}
                    {rows.length === 0 ? <p className="py-2 text-center text-sm text-gray-400">No se extrajeron registros en esta sección.</p> : null}
                    {(!section.singleton || rows.length === 0) ? <Button type="button" variant="secondary" size="sm" onClick={() => addSectionRow(section)}>+ Añadir registro</Button> : null}
                  </div>
                </details>
              );
            })}
          </div>

          <label className={`flex cursor-pointer items-start gap-3 rounded-xl border p-4 ${dataReviewed ? "border-green-200 bg-green-50" : "border-amber-200 bg-amber-50"}`}>
            <input type="checkbox" checked={dataReviewed} onChange={(event) => { setDataReviewed(event.target.checked); setError(""); }} className="mt-1 accent-[var(--ucb-purple)]" />
            <span>
              <span className="block text-sm font-semibold text-gray-800">Confirmo que revisé todos los datos de la hoja de vida</span>
              <span className="mt-1 block text-xs leading-5 text-gray-600">{entryMode === "ocr" ? "Comparé la transcripción con las fotografías, revisé los campos de baja confianza y corregí los errores encontrados." : entryMode === "pdf" ? "Comparé los datos extraídos con el PDF y corregí cualquier diferencia antes de guardar." : "Comprobé que los datos ingresados manualmente están completos y son correctos."} Al guardar, la hoja de vida quedará procesada.</span>
            </span>
          </label>

          {error ? <ErrorMessage text={error} /> : null}
          <div className="sticky bottom-0 flex flex-col-reverse justify-end gap-3 border-t border-gray-100 bg-white py-4 sm:flex-row">
            <Button type="button" variant="ghost" disabled={saving || savedResume !== null} onClick={() => { setPreview(null); setDataReviewed(false); setError(""); }}>Volver al archivo</Button>
            <Button type="button" loading={saving} disabled={!dataReviewed} onClick={() => void confirmImport()}>{savedResume && callId ? "Reintentar postulación" : callId ? "Guardar y crear postulación" : "Confirmar y guardar"}</Button>
          </div>
        </div>
      )}
    </Modal>
  );
}

function fields(...definitions: Array<[string, string, FieldDefinition["type"]?]>): FieldDefinition[] {
  return definitions.map(([key, label, type]) => ({ key, label, type }));
}

function sectionRows(preview: ResumeImportPreview, section: SectionDefinition): ResumeImportRecord[] {
  const value = preview[section.key];
  if (section.singleton) return value && !Array.isArray(value) ? [value as ResumeImportRecord] : [];
  return Array.isArray(value) ? value : [];
}

function withSectionRows(preview: ResumeImportPreview, section: SectionDefinition, rows: ResumeImportRecord[]): ResumeImportPreview {
  return {
    ...preview,
    [section.key]: section.singleton ? rows[0] ?? null : rows,
  };
}

function reviewFieldValue(section: SectionDefinition, row: ResumeImportRecord, field: FieldDefinition) {
  if (section.key === "courses" && field.key === "placeCountry") {
    return row.placeCountry ?? formatPlaceCountry(
      String(row.city ?? ""),
      String(row.country ?? ""),
    );
  }
  return row[field.key] ?? null;
}

function preparePreviewForSubmission(preview: ResumeImportPreview): ResumeImportPreview {
  return {
    ...preview,
    courses: preview.courses.map((course) => {
      const { placeCountry, ...storedFields } = course;
      if (placeCountry === undefined || placeCountry === null) return storedFields;
      const location = parsePlaceCountry(String(placeCountry));
      return {
        ...storedFields,
        city: location.city || null,
        country: location.country || null,
      };
    }),
  };
}

function countRecords(preview: ResumeImportPreview) {
  return SECTIONS.reduce((total, section) => total + sectionRows(preview, section).length, 0);
}

function validatePreview(preview: ResumeImportPreview, mode: "existing" | "new", entryMode: EntryMode) {
  if (!preview.personal?.documentNumber) return "Confirma el número de documento antes de guardar.";
  if (mode === "new") {
    const missing = ["names", "firstLastName", "documentType", "documentNumber", "birthdate"]
      .some((field) => !String(preview.personal?.[field] ?? "").trim());
    if (missing) return "Completa los campos personales obligatorios antes de crear el candidato.";
  }
  for (const section of SECTIONS) {
    const rows = sectionRows(preview, section);
    for (let index = 0; index < rows.length; index += 1) {
      for (const key of section.requiredKeys ?? []) {
        if (!String(rows[index][key] ?? "").trim()) {
          const label = section.fields.find((field) => field.key === key)?.label ?? key;
          return `Completa “${label}” en ${section.title}, registro ${index + 1}.`;
        }
      }
    }
  }
  if (entryMode !== "manual" && countRecords(preview) === 0) return "La hoja de vida debe conservar al menos un registro antes de guardarse.";
  return "";
}

function createManualPreview(candidate: Candidate | null): ResumeImportPreview {
  const personal = candidate?.personalData;
  return {
    personal: candidate ? {
      names: personal?.names ?? "",
      firstLastName: personal?.firstLastName ?? "",
      secondLastName: personal?.secondLastName ?? "",
      marriedLastName: personal?.marriedLastName ?? "",
      documentType: personal?.documentType ?? "CI",
      documentNumber: candidate.documentNumber,
      documentIssuedIn: personal?.documentIssuedIn ?? "",
      gender: personal?.gender ?? "",
      maritalStatus: personal?.maritalStatus ?? "",
      birthdate: personal?.birthdate ?? null,
      birthPlace: personal?.birthPlace ?? "",
      nationality: personal?.nationality ?? "Boliviana",
      email: candidate.email,
      cellphone: personal?.cellphone ?? candidate.phone,
      homeTelephone: personal?.homeTelephone ?? "",
      address: candidate.address,
      zone: personal?.zone ?? "",
      pensionFund: personal?.pensionFund ?? "",
    } : {},
    academicGrades: [],
    languages: [],
    currentJob: null,
    professionalExperiences: [],
    teachingExperiences: [],
    courses: [],
    publications: [],
    auditActivities: [],
    distinctions: [],
    affiliations: [],
    workReferences: [],
    relatives: [],
    warnings: [],
  };
}

function CandidateCombobox({
  search,
  selected,
  results,
  loading,
  open,
  error,
  onOpenChange,
  onSearchChange,
  onSelect,
}: {
  search: string;
  selected: Candidate | null;
  results: Candidate[];
  loading: boolean;
  open: boolean;
  error: string;
  onOpenChange: (open: boolean) => void;
  onSearchChange: (value: string) => void;
  onSelect: (candidate: Candidate) => void;
}) {
  return (
    <div className="relative">
      <label htmlFor="resume-candidate-search" className="mb-1 block text-xs font-semibold uppercase tracking-wide text-gray-600">Candidato</label>
      <div className={`flex items-center rounded-lg border bg-white transition-colors ${selected ? "border-green-300" : "border-gray-200 focus-within:border-[var(--ucb-purple)] focus-within:ring-2 focus-within:ring-purple-100"}`}>
        <svg aria-hidden="true" className="ml-3 h-4 w-4 shrink-0 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="m21 21-4.35-4.35M17 11a6 6 0 1 1-12 0 6 6 0 0 1 12 0Z" /></svg>
        <input
          id="resume-candidate-search"
          role="combobox"
          aria-autocomplete="list"
          aria-expanded={open}
          aria-controls="resume-candidate-results"
          autoComplete="off"
          value={search}
          placeholder="Buscar por nombre, documento o correo..."
          onFocus={() => onOpenChange(true)}
          onBlur={() => window.setTimeout(() => onOpenChange(false), 150)}
          onChange={(event) => onSearchChange(event.target.value)}
          className="min-w-0 flex-1 bg-transparent px-3 py-2.5 text-sm text-gray-800 outline-none placeholder:text-gray-400"
        />
        {loading ? <span className="mr-3 h-4 w-4 animate-spin rounded-full border-2 border-gray-200 border-t-[var(--ucb-purple)]" aria-label="Buscando candidatos" /> : null}
        {!loading && search ? <button type="button" aria-label="Limpiar candidato" onMouseDown={(event) => event.preventDefault()} onClick={() => onSearchChange("")} className="mr-2 rounded p-1 text-gray-400 hover:bg-gray-100 hover:text-gray-700">×</button> : null}
      </div>

      {selected ? <p className="mt-1 text-xs text-green-700">Seleccionado: {selected.name} · Doc. {selected.documentNumber}</p> : <p className="mt-1 text-xs text-gray-400">Escribe al menos parte del nombre, documento o correo.</p>}
      {error ? <p className="mt-1 text-xs text-red-600">{error}</p> : null}

      {open ? (
        <div id="resume-candidate-results" role="listbox" className="absolute z-20 mt-2 max-h-64 w-full overflow-y-auto rounded-xl border border-gray-200 bg-white p-1.5 shadow-xl">
          {loading && results.length === 0 ? <p className="px-3 py-5 text-center text-sm text-gray-400">Buscando candidatos...</p> : null}
          {!loading && results.length === 0 && !error ? <p className="px-3 py-5 text-center text-sm text-gray-400">No se encontraron candidatos.</p> : null}
          {results.map((candidate) => (
            <button
              key={candidate.id}
              type="button"
              role="option"
              aria-selected={selected?.id === candidate.id}
              onMouseDown={(event) => event.preventDefault()}
              onClick={() => onSelect(candidate)}
              className={`block w-full rounded-lg px-3 py-2.5 text-left transition-colors ${selected?.id === candidate.id ? "bg-purple-50" : "hover:bg-gray-50"}`}
            >
              <span className="block text-sm font-semibold text-gray-800">{candidate.name}</span>
              <span className="mt-0.5 block text-xs text-gray-500">Doc. {candidate.documentNumber}{candidate.email ? ` · ${candidate.email}` : ""}</span>
            </button>
          ))}
        </div>
      ) : null}
    </div>
  );
}

function OcrImageSelector({
  files,
  sections,
  error,
  onFilesChange,
  onToggleSection,
}: {
  files: File[];
  sections: string[];
  error: boolean;
  onFilesChange: (files: File[]) => void;
  onToggleSection: (section: string) => void;
}) {
  return (
    <div className="space-y-4">
      <label className={`flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-5 py-7 text-center ${error ? "border-red-300 bg-red-50/40" : "border-gray-200 hover:border-[var(--ucb-purple)]"}`}>
        <span className="text-2xl text-[var(--ucb-purple)]">▧</span>
        <span className="mt-2 text-sm font-semibold text-gray-700">{files.length ? `${files.length} fotografía${files.length === 1 ? "" : "s"} seleccionada${files.length === 1 ? "" : "s"}` : "Seleccionar fotografías del currículum"}</span>
        <span className="mt-1 text-xs text-gray-400">JPG o PNG · hasta 10 imágenes · 10 MB cada una</span>
        <input type="file" required multiple accept="image/jpeg,image/png,.jpg,.jpeg,.png" className="hidden" onChange={(event) => onFilesChange(Array.from(event.target.files ?? []))} />
      </label>
      {files.length ? (
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
          {files.map((image, index) => <div key={`${image.name}-${image.lastModified}-${index}`} className="rounded-lg border border-gray-200 bg-gray-50 px-3 py-2"><p className="truncate text-xs font-semibold text-gray-700" title={image.name}>{index + 1}. {image.name}</p><p className="mt-1 text-[11px] text-gray-400">{formatBytes(image.size)}</p></div>)}
        </div>
      ) : null}
      <fieldset className="rounded-xl border border-gray-200 p-4">
        <legend className="px-1 text-xs font-semibold uppercase tracking-wide text-gray-600">Áreas que debe extraer el OCR</legend>
        <div className="grid gap-2 sm:grid-cols-2">
          {OCR_SECTIONS.map((section) => <label key={section.key} className="flex cursor-pointer items-center gap-2 rounded-lg px-2 py-1.5 text-sm text-gray-700 hover:bg-gray-50"><input type="checkbox" checked={sections.includes(section.key)} onChange={() => onToggleSection(section.key)} className="accent-[var(--ucb-purple)]" /><span>{section.label}</span></label>)}
        </div>
      </fieldset>
      <p className="rounded-lg bg-blue-50 px-4 py-3 text-xs leading-5 text-blue-800">Para mejores resultados, toma cada página de frente, con buena luz, sin sombras y con el texto enfocado. Antes de guardar podrás comparar las fotos con la transcripción.</p>
    </div>
  );
}

function OcrSourcePanel({ files, result }: { files: File[]; result: OcrResumePreview }) {
  const [page, setPage] = useState(0);
  const [showRawText, setShowRawText] = useState(false);
  const imageUrls = useMemo(() => files.map((file) => URL.createObjectURL(file)), [files]);
  useEffect(() => () => imageUrls.forEach((url) => URL.revokeObjectURL(url)), [imageUrls]);
  const current = result.pages[page];
  return (
    <section className="rounded-xl border border-purple-100 bg-purple-50/30 p-4">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div><h3 className="font-bold text-gray-900">Fuente y texto reconocido</h3><p className="mt-1 text-xs text-gray-500">Compara cada fotografía con su transcripción antes de corregir los campos.</p></div>
        <div className="flex items-center gap-2">
          <button type="button" disabled={page === 0} onClick={() => setPage((value) => Math.max(0, value - 1))} className="rounded-lg border border-gray-200 bg-white px-3 py-1.5 text-xs font-semibold disabled:opacity-40">Anterior</button>
          <span className="text-xs font-semibold text-gray-600">{page + 1} / {result.pages.length}</span>
          <button type="button" disabled={page >= result.pages.length - 1} onClick={() => setPage((value) => Math.min(result.pages.length - 1, value + 1))} className="rounded-lg border border-gray-200 bg-white px-3 py-1.5 text-xs font-semibold disabled:opacity-40">Siguiente</button>
        </div>
      </div>
      <div className="grid gap-4 lg:grid-cols-2">
        <div className="flex min-h-72 items-center justify-center overflow-hidden rounded-lg border border-gray-200 bg-gray-900/5">
          {imageUrls[page] ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={imageUrls[page]} alt={`Página ${page + 1} del currículum`} className="max-h-[32rem] w-full object-contain" />
          ) : null}
        </div>
        <div className="min-h-72 rounded-lg border border-gray-200 bg-white p-4">
          <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
            <p className="truncate text-xs font-semibold text-gray-600" title={current?.fileName}>{current?.fileName}</p>
            <div className="flex items-center gap-2">
              {current?.templateAssisted ? <span className="text-[10px] text-gray-500" title="La estructura y las etiquetas fijas se validaron contra la plantilla UCB. Los campos variables conservan su confianza OCR individual.">Plantilla UCB · OCR {current.rawOcrConfidence}%</span> : null}
              <ConfidenceBadge value={current?.confidence} />
            </div>
          </div>
          {current?.templateAssisted ? (
            <div className="mb-3 flex rounded-lg bg-gray-100 p-1 text-xs font-semibold">
              <button type="button" onClick={() => setShowRawText(false)} className={`flex-1 rounded-md px-2 py-1.5 ${!showRawText ? "bg-white text-[var(--ucb-purple)] shadow-sm" : "text-gray-500"}`}>Datos interpretados</button>
              <button type="button" onClick={() => setShowRawText(true)} className={`flex-1 rounded-md px-2 py-1.5 ${showRawText ? "bg-white text-[var(--ucb-purple)] shadow-sm" : "text-gray-500"}`}>OCR bruto</button>
            </div>
          ) : null}
          <pre className="max-h-[26rem] whitespace-pre-wrap overflow-auto font-sans text-xs leading-5 text-gray-700">{(showRawText ? current?.rawText : current?.text) || "No se reconoció texto en esta imagen."}</pre>
        </div>
      </div>
    </section>
  );
}

function ModeOption({ name = "resume-import-mode", checked, title, description, onChange }: { name?: string; checked: boolean; title: string; description: string; onChange: () => void }) {
  return <label className={`cursor-pointer rounded-xl border p-4 transition-colors ${checked ? "border-[var(--ucb-purple)] bg-purple-50/60" : "border-gray-200 hover:border-purple-200"}`}><span className="flex items-start gap-3"><input type="radio" name={name} checked={checked} onChange={onChange} className="mt-1 accent-[var(--ucb-purple)]" /><span><span className="block text-sm font-semibold text-gray-800">{title}</span><span className="mt-1 block text-xs leading-5 text-gray-500">{description}</span></span></span></label>;
}

function LabeledInput({ label, onChange, ...props }: { label: string; onChange: (value: string) => void } & Omit<React.InputHTMLAttributes<HTMLInputElement>, "onChange">) {
  return <label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span><input {...props} onChange={(event) => onChange(event.target.value)} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm" /></label>;
}

function ReviewInput({ field, value, required = false, confidence, onChange }: { field: FieldDefinition; value: ResumeImportValue; required?: boolean; confidence?: number; onChange: (value: ResumeImportValue) => void }) {
  const lowConfidence = confidence !== undefined && confidence < 70;
  const label = `${field.label}${required ? " *" : ""}`;
  const commonClassName = lowConfidence ? "border-amber-400 bg-amber-50/40" : "border-gray-200";

  if (!field.type || field.type === "text") {
    return (
      <TextareaField
        label={label}
        labelAdornment={<ConfidenceBadge value={confidence} />}
        required={required}
        value={String(value ?? "")}
        onChange={(event) => onChange(event.target.value || null)}
        className={commonClassName}
      />
    );
  }

  return <label className="flex flex-col gap-1"><span className="flex items-center justify-between gap-2 text-xs font-semibold uppercase tracking-wide text-gray-500"><span>{label}</span><ConfidenceBadge value={confidence} /></span><input type={field.type} required={required} max={field.type === "date" ? getPresentDateLimit() : undefined} min={field.type === "number" ? 1900 : undefined} value={value ?? ""} onChange={(event) => onChange(field.type === "number" ? (event.target.value ? Number(event.target.value) : null) : event.target.value || null)} className={`rounded-lg border bg-white px-3 py-2 text-sm text-gray-800 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-purple-100 ${commonClassName}`} /></label>;
}

function ConfidenceBadge({ value }: { value?: number }) {
  if (value === undefined) return null;
  const style = value >= 95 ? "bg-green-100 text-green-700" : value >= 85 ? "bg-blue-100 text-blue-700" : "bg-amber-100 text-amber-800";
  return <span className={`shrink-0 rounded-full px-2 py-0.5 text-[10px] font-bold normal-case tracking-normal ${style}`}>{value}%</span>;
}

function ReviewMetric({ label, value }: { label: string; value: string }) {
  return <div className="rounded-xl bg-gray-50 p-3"><p className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</p><p className="mt-1 truncate text-sm font-semibold text-gray-800" title={value}>{value}</p></div>;
}

function ErrorMessage({ text }: { text: string }) {
  return <p role="alert" className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{text}</p>;
}

function formatBytes(value: number) {
  if (value < 1024) return `${value} B`;
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
  return `${(value / 1024 / 1024).toFixed(1)} MB`;
}
