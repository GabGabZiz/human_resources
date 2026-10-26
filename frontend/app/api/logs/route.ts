import { NextRequest, NextResponse } from "next/server";
import { mockQueryLogs } from "@/lib/mocks/logs";
import { Log } from "@/types";

export async function GET(request: NextRequest) {
  const status = request.nextUrl.searchParams.get("status") || undefined;
  if (status && !["success", "warning", "error"].includes(status)) return NextResponse.json({ message: "El estado seleccionado no es válido." }, { status: 400 });
  const result = mockQueryLogs({
    search: request.nextUrl.searchParams.get("search") || undefined,
    module: request.nextUrl.searchParams.get("module") || undefined,
    status: status as Log["status"] | undefined,
    from: request.nextUrl.searchParams.get("from") || undefined,
    to: request.nextUrl.searchParams.get("to") || undefined,
  });
  return NextResponse.json(result, { status: 200 });
}
