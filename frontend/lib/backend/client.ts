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

export async function readBackendBody(response: Response): Promise<unknown> {
  const contentType = response.headers.get("content-type") ?? "";

  if (contentType.includes("application/json")) {
    return response.json();
  }

  const text = await response.text();
  return text ? { message: text } : null;
}
