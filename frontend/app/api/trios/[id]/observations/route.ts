import { authenticatedBackendFetch } from "@/lib/backend/authenticated-fetch";
import { NextRequest, NextResponse } from "next/server";
import { backendErrorMessage, backendUrl, readBackendBody } from "@/lib/backend/client";

interface RouteContext { params: Promise<{ id: string }> }

export async function POST(request: NextRequest, context: RouteContext) {
  const { id } = await context.params;
  try {
    const payload = (await request.json()) as { author?: string; text?: string };
    if (!payload.text?.trim()) {
      return NextResponse.json({ message: "Escribe una observación." }, { status: 400 });
    }
    const response = await authenticatedBackendFetch(backendUrl(`/api/trios/${encodeURIComponent(id)}/observations`), {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify({
        author: payload.author?.trim() || "Usuario",
        text: payload.text.trim(),
      }),
      cache: "no-store",
    });
    const body = await readBackendBody(response);
    if (!response.ok) {
      return NextResponse.json(
        { message: backendErrorMessage(body, "No fue posible registrar la observación.") },
        { status: response.status },
      );
    }
    return NextResponse.json({ observation: body }, { status: 201 });
  } catch (error) {
    console.error("No fue posible registrar la observación de la terna.", error);
    return NextResponse.json({ message: "No fue posible conectar con el backend." }, { status: 502 });
  }
}
