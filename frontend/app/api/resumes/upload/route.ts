import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendResume, toCandidateResume } from "@/lib/backend/resumes";

const MAX_PDF_SIZE = 10 * 1024 * 1024;

export async function POST(request: NextRequest) {
  try {
    const formData = await request.formData();
    const candidateId = String(formData.get("candidateId") ?? "");
    const createCandidate = String(formData.get("createCandidate") ?? "false") === "true";
    const manualEntry = String(formData.get("manualEntry") ?? "false") === "true";
    const reviewConfirmed = String(formData.get("reviewConfirmed") ?? "false") === "true";
    const reviewedData = String(formData.get("reviewedData") ?? "");
    const file = formData.get("file");
    if (!createCandidate && !/^\d+$/.test(candidateId)) {
      return NextResponse.json({ message: "Selecciona un candidato válido." }, { status: 400 });
    }
    if (!manualEntry && (!(file instanceof File) || file.size === 0)) {
      return NextResponse.json({ message: "Selecciona un archivo PDF." }, { status: 400 });
    }
    if (!reviewConfirmed) {
      return NextResponse.json({ message: "Confirma que revisaste todos los datos de la hoja de vida." }, { status: 400 });
    }
    if (!manualEntry && file instanceof File && (
      !file.name.toLowerCase().endsWith(".pdf")
      || (file.type !== "" && file.type !== "application/pdf")
    )) {
      return NextResponse.json({ message: "Solo se permiten archivos PDF." }, { status: 400 });
    }
    if (!manualEntry && file instanceof File && file.size > MAX_PDF_SIZE) {
      return NextResponse.json({ message: "El PDF no puede superar los 10 MB." }, { status: 413 });
    }
    formData.delete("candidateId");
    formData.delete("createCandidate");
    formData.delete("manualEntry");
    formData.delete("reviewConfirmed");
    formData.delete("reviewedData");
    if (manualEntry && !reviewedData) {
      return NextResponse.json({ message: "Completa los datos de la hoja de vida manual." }, { status: 400 });
    }
    if (reviewedData) {
      try {
        JSON.parse(reviewedData);
      } catch {
        return NextResponse.json({ message: "Los datos revisados no tienen un formato válido." }, { status: 400 });
      }
      formData.set("data", new Blob([reviewedData], { type: "application/json" }), "reviewed-data.json");
    }
    const target = manualEntry
      ? createCandidate
        ? "/api/resumes/manual"
        : `/api/candidates/${encodeURIComponent(candidateId)}/resumes/manual`
      : reviewedData
      ? createCandidate
        ? "/api/resumes/import/confirmed"
        : `/api/candidates/${encodeURIComponent(candidateId)}/resumes/import/confirmed`
      : createCandidate
        ? "/api/resumes/import"
        : `/api/candidates/${encodeURIComponent(candidateId)}/resumes/import`;
    const response = await authenticatedBackendFetch(backendUrl(target),
      { method: "POST", headers: { Accept: "application/json" }, body: formData, cache: "no-store" },
    );
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible subir la hoja de vida.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ resume: toCandidateResume(body as BackendResume) }, { status: 201 });
  } catch (error) {
    console.error("No fue posible subir la hoja de vida.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
