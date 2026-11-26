import { NextResponse } from "next/server";

export async function POST() {
  return NextResponse.json(
    { message: "El registro público está deshabilitado. Un administrador debe crear la cuenta." },
    { status: 403 },
  );
}
