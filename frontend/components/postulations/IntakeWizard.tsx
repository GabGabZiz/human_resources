"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { Button } from "@/components/ui";
import ManualIntake from "./ManualIntake";
import TemplateIntake from "./TemplateIntake";
import OcrIntake from "./OcrIntake";

export type IntakeMode = "manual" | "template" | "ocr";

export default function IntakeWizard() {
  return (
    <RequireAuth>
      <IntakeContent />
    </RequireAuth>
  );
}

function IntakeContent() {
  const router = useRouter();
  const { user } = useAuth();
  const [mode, setMode] = useState<IntakeMode | null>(null);

  if (!user) return null;

  return (
    <AppShell user={user} pageTitle="Ingreso de postulaciones">
      <div className="mx-auto max-w-6xl">
        <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <button
              type="button"
              onClick={() => (mode ? setMode(null) : router.push("/home/postulations"))}
              className="mb-2 inline-flex items-center gap-2 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]"
            >
              <span aria-hidden="true">←</span>
              {mode ? "Cambiar método de ingreso" : "Volver a postulaciones"}
            </button>
            <h1 className="text-2xl font-bold tracking-tight text-gray-900">
              Ingreso de postulaciones
            </h1>
            <p className="mt-1 text-sm text-gray-500">
              Registra una persona, importa una plantilla o revisa un CV mediante OCR.
            </p>
          </div>
          {mode ? (
            <Button variant="ghost" onClick={() => setMode(null)}>
              Cambiar método
            </Button>
          ) : null}
        </div>

        {!mode ? <ModeSelector onSelect={setMode} /> : null}
        {mode === "manual" ? <ManualIntake /> : null}
        {mode === "template" ? <TemplateIntake /> : null}
        {mode === "ocr" ? <OcrIntake /> : null}
      </div>
    </AppShell>
  );
}

function ModeSelector({ onSelect }: { onSelect: (mode: IntakeMode) => void }) {
  const options: Array<{
    mode: IntakeMode;
    title: string;
    description: string;
    icon: string;
    details: string[];
  }> = [
    {
      mode: "manual",
      title: "Registro manual",
      description: "Para ingresar una postulación individual con sus datos principales.",
      icon: "✎",
      details: ["Formulario por secciones", "Validación inmediata", "Adjuntar CV"],
    },
    {
      mode: "template",
      title: "Importar plantilla",
      description: "Para registrar varias postulaciones desde un archivo CSV o Excel.",
      icon: "⇧",
      details: ["Mapeo de columnas", "Validación por fila", "Reporte de resultados"],
    },
    {
      mode: "ocr",
      title: "Extraer desde CV",
      description: "Para cargar un PDF o imagen, revisar la extracción y confirmar los datos.",
      icon: "◎",
      details: ["Campos editables", "Nivel de confianza", "Confirmación antes de guardar"],
    },
  ];

  return (
    <div className="grid grid-cols-1 gap-5 lg:grid-cols-3">
      {options.map((option) => (
        <button
          key={option.mode}
          type="button"
          onClick={() => onSelect(option.mode)}
          className="group rounded-2xl border border-gray-200 bg-white p-6 text-left shadow-sm transition hover:-translate-y-0.5 hover:border-[var(--ucb-purple)] hover:shadow-md focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/30"
        >
          <span className="mb-5 flex h-12 w-12 items-center justify-center rounded-xl bg-purple-50 text-2xl font-bold text-[var(--ucb-purple)] group-hover:bg-[var(--ucb-purple)] group-hover:text-white">
            {option.icon}
          </span>
          <h2 className="text-lg font-bold text-gray-900">{option.title}</h2>
          <p className="mt-2 min-h-12 text-sm leading-6 text-gray-500">
            {option.description}
          </p>
          <ul className="mt-5 space-y-2 border-t border-gray-100 pt-4 text-sm text-gray-600">
            {option.details.map((detail) => (
              <li key={detail} className="flex items-center gap-2">
                <span className="text-green-600">✓</span>
                {detail}
              </li>
            ))}
          </ul>
          <span className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-[var(--ucb-purple)]">
            Comenzar <span aria-hidden="true">→</span>
          </span>
        </button>
      ))}
    </div>
  );
}

export function StepIndicator({
  steps,
  current,
}: {
  steps: string[];
  current: number;
}) {
  return (
    <ol className="mb-6 grid gap-2 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm sm:grid-flow-col sm:auto-cols-fr">
      {steps.map((step, index) => {
        const number = index + 1;
        const complete = number < current;
        const active = number === current;
        return (
          <li key={step} className="flex items-center gap-3">
            <span className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-xs font-bold ${complete ? "bg-green-100 text-green-700" : active ? "bg-[var(--ucb-purple)] text-white" : "bg-gray-100 text-gray-400"}`}>
              {complete ? "✓" : number}
            </span>
            <span className={`text-xs font-semibold ${active ? "text-gray-900" : "text-gray-500"}`}>{step}</span>
          </li>
        );
      })}
    </ol>
  );
}

export function SuccessPanel({
  title,
  description,
  onAgain,
}: {
  title: string;
  description: string;
  onAgain: () => void;
}) {
  const router = useRouter();
  return (
    <div className="rounded-2xl border border-green-100 bg-white px-6 py-14 text-center shadow-sm">
      <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-green-100 text-2xl font-bold text-green-700">✓</div>
      <h2 className="mt-5 text-xl font-bold text-gray-900">{title}</h2>
      <p className="mx-auto mt-2 max-w-lg text-sm leading-6 text-gray-500">{description}</p>
      <div className="mt-6 flex flex-wrap justify-center gap-3">
        <Button variant="secondary" onClick={onAgain}>Registrar otra</Button>
        <Button onClick={() => router.push("/home/postulations")}>Ver postulaciones</Button>
      </div>
    </div>
  );
}

export function SectionCard({
  title,
  description,
  children,
}: {
  title: string;
  description?: string;
  children: React.ReactNode;
}) {
  return (
    <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
      <h2 className="text-base font-bold text-gray-900">{title}</h2>
      {description ? <p className="mt-1 text-sm text-gray-500">{description}</p> : null}
      <div className="mt-5">{children}</div>
    </section>
  );
}
