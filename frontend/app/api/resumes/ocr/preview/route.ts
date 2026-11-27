import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

const MAX_IMAGE_SIZE = 10 * 1024 * 1024;
const MAX_TOTAL_SIZE = 40 * 1024 * 1024;
const MAX_IMAGES = 10;
const ACCEPTED_TYPES = new Set(["image/jpeg", "image/png"]);

export async function POST(request: NextRequest) {
  try {
    const source = await request.formData();
    const files = source.getAll("files").filter((value): value is File => value instanceof File);
    const validation = validateImages(files);
    if (validation) return NextResponse.json({ message: validation.message }, { status: validation.status });

    const body = new FormData();
    files.forEach((file) => body.append("files", file));
    const sections = source.getAll("sections").map(String).filter(Boolean);
    if (sections.length > 0) body.set("sections", sections.join(","));
    const response = await authenticatedBackendFetch(backendUrl("/api/resumes/ocr/preview"), {
      method: "POST",
      headers: { Accept: "application/json" },
      body,
      cache: "no-store",
    });
    const data = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(data, "No fue posible procesar las fotografías con OCR.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ result: data });
  } catch (error) {
    console.error("No fue posible procesar las fotografías con OCR.", error);
    return NextResponse.json(
      { message: "No fue posible conectar con el backend. Verifica que Spring Boot esté activo." },
      { status: 502 },
    );
  }
}

function validateImages(files: File[]) {
  if (files.length === 0) return { message: "Selecciona al menos una fotografía.", status: 400 };
  if (files.length > MAX_IMAGES) return { message: `Solo se permiten ${MAX_IMAGES} imágenes.`, status: 400 };
  if (files.reduce((total, file) => total + file.size, 0) > MAX_TOTAL_SIZE) {
    return { message: "Las imágenes no pueden superar 40 MB en total.", status: 413 };
  }
  for (const file of files) {
    const extensionValid = /\.(jpe?g|png)$/i.test(file.name);
    if (!extensionValid || (file.type !== "" && !ACCEPTED_TYPES.has(file.type))) {
      return { message: "Solo se permiten imágenes JPG, JPEG o PNG.", status: 400 };
    }
    if (file.size === 0 || file.size > MAX_IMAGE_SIZE) {
      return { message: "Cada imagen debe tener contenido y ocupar como máximo 10 MB.", status: 413 };
    }
  }
  return null;
}
