import { NextRequest, NextResponse } from "next/server";
import { mockGetSettings, mockSaveSettings } from "@/lib/mocks/settings";
import { SettingsData } from "@/types";

export async function GET() {
  const result = mockGetSettings();
  return NextResponse.json(result, { status: 200 });
}

export async function PUT(req: NextRequest) {
  const payload = (await req.json()) as SettingsData;
  const result = mockSaveSettings(payload);
  return NextResponse.json(result, { status: 200 });
}
