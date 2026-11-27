import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";
import { BackendResume, toCandidateResume } from "@/lib/backend/resumes";

const MAX_IMAGE_SIZE = 10 * 1024 * 1024;
const MAX_TOTAL_SIZE = 40 * 1024 * 1024;

export async function POST(request: NextRequest) {
  try {
    const formData = await request.formData();
    const candidateId = String(formData.get("candidateId") ?? "");
    const createCandidate = String(formData.get("createCandidate") ?? "false") === "true";
    const reviewConfirmed = String(formData.get("reviewConfirmed") ?? "false") === "true";
    const reviewedData = String(formData.get("reviewedData") ?? "");
    const files = formData.getAll("files").filter((value): value is File => value instanceof File);
    if (!createCandidate && !/^\d+$/.test(candidateId)) {
      return NextResponse.json({ message: "Selecciona un candidato válido." }, { status: 400 });
    }
    if (!reviewedData) {
      return NextResponse.json({ message: "Faltan los datos OCR revisados." }, { status: 400 });
    }
    if (!reviewConfirmed) {
      return NextResponse.json({ message: "Confirma que revisaste todos los datos de la hoja de vida." }, { status: 400 });
    }
    if (files.length === 0 || files.length > 10) {
      return NextResponse.json({ message: "Selecciona entre 1 y 10 imágenes." }, { status: 400 });
    }
    if (files.some((file) => file.size === 0 || file.size > MAX_IMAGE_SIZE)
      || files.reduce((total, file) => total + file.size, 0) > MAX_TOTAL_SIZE) {
      return NextResponse.json({ message: "Las imágenes superan el tamaño permitido." }, { status: 413 });
    }
    try {
      JSON.parse(reviewedData);
    } catch {
      return NextResponse.json({ message: "Los datos OCR revisados no tienen un formato válido." }, { status: 400 });
    }

    formData.delete("candidateId");
    formData.delete("createCandidate");
    formData.delete("reviewConfirmed");
    formData.delete("reviewedData");
    formData.set("data", new Blob([reviewedData], { type: "application/json" }), "reviewed-data.json");
    const target = createCandidate
      ? "/api/resumes/ocr/confirmed"
      : `/api/candidates/${encodeURIComponent(candidateId)}/resumes/ocr/confirmed`;
    const response = await authenticatedBackendFetch(backendUrl(target), {
      method: "POST",
      headers: { Accept: "application/json" },
      body: formData,
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible guardar la hoja de vida procesada con OCR.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ resume: toCandidateResume(body as BackendResume) }, { status: 201 });
  } catch (error) {
    console.error("No fue posible guardar la hoja de vida OCR.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}
