"use client";

interface FormValidationSummaryProps {
  errors: Partial<Record<string, string | undefined>>;
  title?: string;
}

export default function FormValidationSummary({
  errors,
  title = "Revisa los datos antes de continuar",
}: FormValidationSummaryProps) {
  const entries = Object.entries(errors).filter(
    (entry): entry is [string, string] => Boolean(entry[1]),
  );
  if (entries.length === 0) return null;

  return (
    <div role="alert" aria-live="polite" className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-red-800">
      <p className="text-sm font-semibold">{title}</p>
      <p className="mt-1 text-xs">
        {entries.length === 1
          ? "Hay 1 campo pendiente."
          : `Hay ${entries.length} campos pendientes.`}
      </p>
      <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">
        {entries.map(([field, message]) => (
          <li key={field}>
            <button
              type="button"
              className="text-left underline decoration-red-300 underline-offset-2 hover:decoration-red-700"
              onClick={() => {
                const element = document.querySelector<HTMLElement>(`[name="${CSS.escape(field)}"]`);
                element?.focus();
              }}
            >
              {message}
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
