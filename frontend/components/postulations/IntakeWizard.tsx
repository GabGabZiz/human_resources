"use client";

import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { Button } from "@/components/ui";
import ManualIntake from "./ManualIntake";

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

  if (!user) return null;

  return (
    <AppShell user={user} pageTitle="Ingreso de postulaciones">
      <div className="mx-auto max-w-6xl">
        <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <button
              type="button"
              onClick={() => router.push("/home/postulations")}
              className="mb-2 inline-flex items-center gap-2 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]"
            >
              <span aria-hidden="true">←</span>
              Volver a postulaciones
            </button>
            <h1 className="text-2xl font-bold tracking-tight text-gray-900">
              Nueva postulación
            </h1>
            <p className="mt-1 text-sm text-gray-500">
              Vincula un candidato y una versión de su hoja de vida con una convocatoria abierta.
            </p>
          </div>
          <Button variant="secondary" onClick={() => router.push("/home/resumes")}>Gestionar hojas de vida</Button>
        </div>

        <div className="mb-5 rounded-xl border border-blue-100 bg-blue-50 px-4 py-3 text-sm leading-6 text-blue-800">
          Si el candidato todavía no está registrado, créalo primero desde su PDF UCB en <button type="button" className="font-semibold underline" onClick={() => router.push("/home/resumes")}>Hojas de vida</button>. Aquí solo se registra su participación en una convocatoria, evitando duplicar sus datos personales.
        </div>
        <ManualIntake />
      </div>
    </AppShell>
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
