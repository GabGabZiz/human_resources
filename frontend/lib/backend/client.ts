const DEFAULT_BACKEND_API_URL = "http://localhost:8080";

function getBackendApiUrl(): string {
  return (process.env.BACKEND_API_URL ?? DEFAULT_BACKEND_API_URL).replace(
    /\/+$/,
    "",
  );
}

export function backendUrl(path: string): string {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  return `${getBackendApiUrl()}${normalizedPath}`;
}

function parseJson(value: string): unknown | undefined {
  const normalized = value.trim();
  if (!normalized) return undefined;

  try {
    return JSON.parse(normalized) as unknown;
  } catch {
    return undefined;
  }
}

function parseNestedJson(value: unknown): unknown {
  let result = value;
  for (let depth = 0; depth < 2 && typeof result === "string"; depth += 1) {
    const parsed = parseJson(result);
    if (parsed === undefined) break;
    result = parsed;
  }
  return result;
}

export async function readBackendBody(response: Response): Promise<unknown> {
  const text = await response.text();
  if (!text.trim()) return null;

  const parsed = parseNestedJson(text);
  return typeof parsed === "string" ? { message: parsed } : parsed;
}

const FIELD_LABELS: Record<string, string> = {
  firstLastName: "Primer apellido",
  secondLastName: "Segundo apellido",
  names: "Nombres",
  documentType: "Tipo de documento",
  documentNumber: "Número de documento",
  documentIssuedIn: "Lugar de expedición",
  birthdate: "Fecha de nacimiento",
  email: "Correo",
  cellphone: "Celular",
  homeTelephone: "Teléfono",
  title: "Título",
  description: "Descripción",
  requirements: "Requisitos",
  unit: "Unidad",
  publicationDate: "Fecha de publicación",
  deadline: "Fecha límite",
  state: "Estado",
  resumeId: "Hoja de vida",
  receptionDate: "Fecha de recepción",
  scores: "Calificaciones",
  criteria: "Criterios",
  members: "Integrantes",
};

function fieldLabel(field: string): string {
  const base = field.replace(/\[[^\]]+\]/g, "").split(".").at(-1) ?? field;
  return FIELD_LABELS[base]
    ?? base.replace(/([a-záéíóú])([A-ZÁÉÍÓÚ])/g, "$1 $2").replace(/^./, (value) => value.toUpperCase());
}

function validationMessages(errors: unknown): string[] {
  if (!errors || typeof errors !== "object") return [];

  return Object.entries(errors).flatMap(([field, value]) => {
    if (typeof value === "string" && value.trim()) return [`${fieldLabel(field)}: ${value.trim()}`];
    if (Array.isArray(value)) {
      return value.filter(
        (entry): entry is string => typeof entry === "string" && Boolean(entry.trim()),
      ).map((entry) => `${fieldLabel(field)}: ${entry.trim()}`);
    }
    return [];
  });
}

export function backendErrorMessage(
  body: unknown,
  fallback: string,
): string {
  const normalizedBody = parseNestedJson(body);
  if (typeof normalizedBody === "string") {
    return normalizedBody.trim() || fallback;
  }
  if (!normalizedBody || typeof normalizedBody !== "object") return fallback;

  const error = normalizedBody as {
    message?: unknown;
    detail?: unknown;
    title?: unknown;
    errors?: unknown;
  };

  const messages = validationMessages(error.errors);
  if (messages.length > 0) return messages.join(" ");
  if (typeof error.detail === "string" && error.detail.trim()) {
    return backendErrorMessage(error.detail, fallback);
  }
  if (typeof error.message === "string" && error.message.trim()) {
    return backendErrorMessage(error.message, fallback);
  }
  if (typeof error.title === "string" && error.title.trim()) {
    return error.title.trim();
  }
  return fallback;
}
