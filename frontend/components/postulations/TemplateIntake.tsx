"use client";

import { useMemo, useState } from "react";
import { Button } from "@/components/ui";
import { PostulationImportRow } from "@/types";
import { SectionCard, StepIndicator } from "./IntakeWizard";

type SourceRow = Record<string, string>;
type TargetField = "candidateName" | "email" | "documentNumber" | "convocatoryTitle";
type Mapping = Record<TargetField, string>;
type RowResult = PostulationImportRow & { row: number; status: "valid" | "observed" | "duplicate" | "rejected"; issue: string };

const EMPTY_MAPPING: Mapping = { candidateName: "", email: "", documentNumber: "", convocatoryTitle: "" };

export default function TemplateIntake() {
  const [step, setStep] = useState(1);
  const [file, setFile] = useState<File | null>(null);
  const [columns, setColumns] = useState<string[]>([]);
  const [rows, setRows] = useState<SourceRow[]>([]);
  const [mapping, setMapping] = useState<Mapping>(EMPTY_MAPPING);
  const [fileError, setFileError] = useState("");
  const [importing, setImporting] = useState(false);
  const [importError, setImportError] = useState("");
  const [imported, setImported] = useState(0);

  const results = useMemo(() => validateRows(rows, mapping), [rows, mapping]);
  const summary = useMemo(
    () => ({
      valid: results.filter((row) => row.status === "valid" || row.status === "observed").length,
      observed: results.filter((row) => row.status === "observed").length,
      duplicate: results.filter((row) => row.status === "duplicate").length,
      rejected: results.filter((row) => row.status === "rejected").length,
    }),
    [results],
  );

  async function selectFile(selected: File | null) {
    if (!selected) return;
    setFileError("");
    const extension = selected.name.split(".").pop()?.toLowerCase();
    if (!extension || !["csv", "xlsx", "xls"].includes(extension)) {
      setFileError("Selecciona un archivo CSV, XLSX o XLS.");
      return;
    }
    setFile(selected);
    if (extension === "csv") {
      const parsed = parseCsv(await selected.text());
      if (parsed.columns.length === 0 || parsed.rows.length === 0) {
        setFileError("El archivo no contiene encabezados y filas utilizables.");
        return;
      }
      setColumns(parsed.columns);
      setRows(parsed.rows);
      setMapping(suggestMapping(parsed.columns));
    } else {
      const exampleColumns = ["Nombre", "Correo", "Documento", "Convocatoria"];
      setColumns(exampleColumns);
      setRows([
        { Nombre: "Ana Rojas", Correo: "ana.rojas@email.com", Documento: "7845123", Convocatoria: "Convocatoria para Desarrollador Frontend" },
        { Nombre: "Luis Pérez", Correo: "luis.perez@email.com", Documento: "6598741", Convocatoria: "Convocatoria para Analista de Datos" },
        { Nombre: "", Correo: "fila.incompleta@email.com", Documento: "", Convocatoria: "Convocatoria para Analista de Datos" },
      ]);
      setMapping(suggestMapping(exampleColumns));
    }
  }

  function continueFromFile() {
    if (!file || rows.length === 0) {
      setFileError("Selecciona una plantilla con datos antes de continuar.");
      return;
    }
    setStep(2);
  }

  function continueFromMapping() {
    if (!mapping.candidateName || !mapping.convocatoryTitle) return;
    setStep(3);
  }

  async function importRows() {
    const validRows = results
      .filter((row) => row.status === "valid" || row.status === "observed")
      .map(({ candidateName, email, documentNumber, convocatoryTitle }) => ({ candidateName, email, documentNumber, convocatoryTitle }));
    setImporting(true);
    setImportError("");
    try {
      const response = await fetch("/api/postulations/import", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ rows: validRows }),
      });
      const data = (await response.json()) as { imported?: number; message?: string };
      if (!response.ok) throw new Error(data.message ?? "No fue posible importar.");
      setImported(data.imported ?? validRows.length);
      setStep(4);
    } catch (error) {
      setImportError(error instanceof Error ? error.message : "No fue posible importar las filas.");
    } finally {
      setImporting(false);
    }
  }

  function reset() {
    setStep(1); setFile(null); setColumns([]); setRows([]); setMapping(EMPTY_MAPPING); setImported(0); setImportError("");
  }

  return (
    <div>
      <StepIndicator steps={["Archivo", "Mapeo", "Validación", "Resultado"]} current={step} />
      {step === 1 ? (
        <SectionCard title="Selecciona la plantilla" description="La primera fila debe contener los encabezados de las columnas.">
          <label className={`flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-5 py-12 text-center transition hover:border-[var(--ucb-purple)] ${fileError ? "border-red-300 bg-red-50/30" : "border-gray-200"}`}>
            <span className="text-3xl text-[var(--ucb-purple)]">⇧</span>
            <span className="mt-3 text-sm font-semibold text-gray-800">{file ? file.name : "Arrastra o selecciona un archivo"}</span>
            <span className="mt-1 text-xs text-gray-400">CSV, XLSX o XLS · máximo recomendado 10 MB</span>
            <input type="file" accept=".csv,.xlsx,.xls" className="hidden" onChange={(event) => void selectFile(event.target.files?.[0] ?? null)} />
          </label>
          {file ? <div className="mt-4 grid grid-cols-2 gap-3 rounded-xl bg-gray-50 p-4 text-sm sm:grid-cols-4"><Metric label="Archivo" value={file.name} /><Metric label="Tamaño" value={`${Math.max(1, Math.round(file.size / 1024))} KB`} /><Metric label="Columnas" value={String(columns.length)} /><Metric label="Filas detectadas" value={String(rows.length)} /></div> : null}
          {fileError ? <p className="mt-3 text-sm text-red-600">{fileError}</p> : null}
        </SectionCard>
      ) : null}

      {step === 2 ? (
        <SectionCard title="Mapea las columnas" description="Relaciona los encabezados del archivo con los datos del sistema.">
          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <MapSelect label="Nombre completo" required value={mapping.candidateName} columns={columns} onChange={(value) => setMapping((current) => ({ ...current, candidateName: value }))} />
            <MapSelect label="Convocatoria" required value={mapping.convocatoryTitle} columns={columns} onChange={(value) => setMapping((current) => ({ ...current, convocatoryTitle: value }))} />
            <MapSelect label="Correo electrónico" value={mapping.email} columns={columns} onChange={(value) => setMapping((current) => ({ ...current, email: value }))} />
            <MapSelect label="Número de documento" value={mapping.documentNumber} columns={columns} onChange={(value) => setMapping((current) => ({ ...current, documentNumber: value }))} />
          </div>
          {rows[0] ? <div className="mt-6 overflow-x-auto"><p className="mb-2 text-xs font-semibold uppercase tracking-wide text-gray-400">Vista previa de la primera fila</p><table className="min-w-full text-sm"><thead><tr>{columns.map((column) => <th key={column} className="border-b border-gray-100 px-3 py-2 text-left text-xs text-gray-400">{column}</th>)}</tr></thead><tbody><tr>{columns.map((column) => <td key={column} className="px-3 py-2 text-gray-700">{rows[0][column] || "—"}</td>)}</tr></tbody></table></div> : null}
        </SectionCard>
      ) : null}

      {step === 3 ? (
        <div className="space-y-5">
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4"><SummaryCard label="Listas para importar" value={summary.valid} color="green" /><SummaryCard label="Observadas" value={summary.observed} color="amber" /><SummaryCard label="Duplicadas" value={summary.duplicate} color="purple" /><SummaryCard label="Rechazadas" value={summary.rejected} color="red" /></div>
          <SectionCard title="Resultado de validación" description="Las filas duplicadas o rechazadas no serán importadas.">
            <div className="overflow-x-auto"><table className="min-w-full text-sm"><thead><tr className="border-b border-gray-100 text-left text-xs uppercase tracking-wide text-gray-400"><th className="px-3 py-3">Fila</th><th className="px-3 py-3">Candidato</th><th className="px-3 py-3">Convocatoria</th><th className="px-3 py-3">Estado</th><th className="px-3 py-3">Detalle</th></tr></thead><tbody>{results.slice(0, 10).map((row) => <tr key={row.row} className="border-b border-gray-50"><td className="px-3 py-3">{row.row}</td><td className="px-3 py-3 font-medium text-gray-800">{row.candidateName || "Sin nombre"}</td><td className="px-3 py-3 text-gray-600">{row.convocatoryTitle || "—"}</td><td className="px-3 py-3"><Status status={row.status} /></td><td className="px-3 py-3 text-gray-500">{row.issue || "Sin observaciones"}</td></tr>)}</tbody></table></div>
            {importError ? <p className="mt-4 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{importError}</p> : null}
          </SectionCard>
        </div>
      ) : null}

      {step === 4 ? (
        <div className="rounded-2xl border border-green-100 bg-white px-6 py-12 text-center shadow-sm"><div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-green-100 text-2xl font-bold text-green-700">✓</div><h2 className="mt-5 text-xl font-bold text-gray-900">Importación completada</h2><p className="mt-2 text-sm text-gray-500">Se registraron {imported} postulaciones. Las filas observadas, duplicadas o rechazadas permanecen en el reporte.</p><div className="mt-6 flex flex-wrap justify-center gap-3"><Button variant="secondary" onClick={() => downloadReport(results)}>Descargar reporte CSV</Button><Button onClick={reset}>Importar otra plantilla</Button></div></div>
      ) : null}

      {step < 4 ? <div className="mt-5 flex justify-between"><Button variant="ghost" disabled={step === 1 || importing} onClick={() => setStep((current) => current - 1)}>Anterior</Button>{step === 1 ? <Button onClick={continueFromFile}>Continuar</Button> : null}{step === 2 ? <Button disabled={!mapping.candidateName || !mapping.convocatoryTitle} onClick={continueFromMapping}>Validar filas</Button> : null}{step === 3 ? <Button disabled={summary.valid === 0} loading={importing} onClick={importRows}>Importar {summary.valid} filas</Button> : null}</div> : null}
    </div>
  );
}

function parseCsv(text: string) {
  const lines = text.replace(/^\uFEFF/, "").split(/\r?\n/).filter((line) => line.trim());
  if (lines.length < 2) return { columns: [] as string[], rows: [] as SourceRow[] };
  const delimiter = lines[0].includes(";") ? ";" : ",";
  const columns = splitCsvLine(lines[0], delimiter).map((value) => value.trim());
  const rows = lines.slice(1).map((line) => { const values = splitCsvLine(line, delimiter); return Object.fromEntries(columns.map((column, index) => [column, values[index]?.trim() ?? ""])); });
  return { columns, rows };
}

function splitCsvLine(line: string, delimiter: string) {
  const values: string[] = []; let current = ""; let quoted = false;
  for (let index = 0; index < line.length; index += 1) { const char = line[index]; if (char === '"') { if (quoted && line[index + 1] === '"') { current += '"'; index += 1; } else quoted = !quoted; } else if (char === delimiter && !quoted) { values.push(current); current = ""; } else current += char; }
  values.push(current); return values;
}

function suggestMapping(columns: string[]): Mapping {
  const find = (terms: string[]) => columns.find((column) => terms.some((term) => column.toLowerCase().includes(term))) ?? "";
  return { candidateName: find(["nombre", "candidato", "name"]), email: find(["correo", "email"]), documentNumber: find(["documento", "ci", "dni"]), convocatoryTitle: find(["convocatoria", "vacante", "puesto"]) };
}

function validateRows(rows: SourceRow[], mapping: Mapping): RowResult[] {
  const seen = new Set<string>();
  return rows.map((source, index) => {
    const row: PostulationImportRow = { candidateName: source[mapping.candidateName] ?? "", convocatoryTitle: source[mapping.convocatoryTitle] ?? "", email: mapping.email ? source[mapping.email] : "", documentNumber: mapping.documentNumber ? source[mapping.documentNumber] : "" };
    if (!row.candidateName || !row.convocatoryTitle) return { ...row, row: index + 2, status: "rejected", issue: "Faltan nombre o convocatoria." };
    const key = (row.documentNumber || row.email || row.candidateName).toLowerCase();
    if (seen.has(key)) return { ...row, row: index + 2, status: "duplicate", issue: "Posible duplicado dentro del archivo." };
    seen.add(key);
    if (!row.email && !row.documentNumber) return { ...row, row: index + 2, status: "observed", issue: "Sin correo ni documento; requiere revisión." };
    return { ...row, row: index + 2, status: "valid", issue: "" };
  });
}

function MapSelect({ label, required = false, value, columns, onChange }: { label: string; required?: boolean; value: string; columns: string[]; onChange: (value: string) => void }) { return <label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}{required ? " *" : ""}</span><select value={value} onChange={(event) => onChange(event.target.value)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20"><option value="">No importar</option>{columns.map((column) => <option key={column} value={column}>{column}</option>)}</select></label>; }
function Metric({ label, value }: { label: string; value: string }) { return <div className="min-w-0"><p className="text-xs text-gray-400">{label}</p><p className="mt-1 truncate font-semibold text-gray-800" title={value}>{value}</p></div>; }
function SummaryCard({ label, value, color }: { label: string; value: number; color: "green" | "amber" | "purple" | "red" }) { const styles = { green: "bg-green-50 text-green-700", amber: "bg-amber-50 text-amber-700", purple: "bg-purple-50 text-purple-700", red: "bg-red-50 text-red-700" }; return <div className={`rounded-2xl p-4 ${styles[color]}`}><p className="text-2xl font-bold">{value}</p><p className="mt-1 text-xs font-semibold">{label}</p></div>; }
function Status({ status }: { status: RowResult["status"] }) { const labels = { valid: "Válida", observed: "Observada", duplicate: "Duplicada", rejected: "Rechazada" }; const styles = { valid: "bg-green-50 text-green-700", observed: "bg-amber-50 text-amber-700", duplicate: "bg-purple-50 text-purple-700", rejected: "bg-red-50 text-red-700" }; return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${styles[status]}`}>{labels[status]}</span>; }
function downloadReport(results: RowResult[]) { const header = "fila,candidato,convocatoria,estado,detalle"; const lines = results.map((row) => [row.row, row.candidateName, row.convocatoryTitle, row.status, row.issue].map((value) => `"${String(value).replaceAll('"', '""')}"`).join(",")); const blob = new Blob([[header, ...lines].join("\n")], { type: "text/csv;charset=utf-8" }); const url = URL.createObjectURL(blob); const link = document.createElement("a"); link.href = url; link.download = "reporte-importacion-postulaciones.csv"; link.click(); URL.revokeObjectURL(url); }
