"use client";

import Button from "./Button";

export function TableSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <div className="overflow-hidden rounded-2xl border border-gray-100 bg-white shadow-sm">
      <div className="h-12 animate-pulse border-b border-gray-100 bg-gray-50" />
      {Array.from({ length: rows }).map((_, index) => (
        <div key={index} className="flex gap-5 border-b border-gray-50 px-5 py-4">
          <span className="h-4 w-8 animate-pulse rounded bg-gray-100" />
          <span className="h-4 w-1/4 animate-pulse rounded bg-gray-100" />
          <span className="h-4 w-1/3 animate-pulse rounded bg-gray-100" />
          <span className="h-4 w-24 animate-pulse rounded bg-gray-100" />
        </div>
      ))}
    </div>
  );
}

export function ErrorState({
  message,
  onRetry,
}: {
  message: string;
  onRetry: () => void;
}) {
  return (
    <div className="rounded-2xl border border-red-100 bg-white px-6 py-12 text-center shadow-sm">
      <div className="mx-auto mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-red-50 text-red-600">
        !
      </div>
      <h2 className="font-semibold text-gray-900">No pudimos cargar la información</h2>
      <p className="mx-auto mt-2 max-w-md text-sm text-gray-500">{message}</p>
      <Button className="mt-5" variant="secondary" onClick={onRetry}>
        Reintentar
      </Button>
    </div>
  );
}

export function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="rounded-2xl border border-dashed border-gray-200 bg-white px-6 py-14 text-center">
      <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-purple-50 text-xl text-[var(--ucb-purple)]">
        +
      </div>
      <h2 className="font-semibold text-gray-900">{title}</h2>
      <p className="mx-auto mt-2 max-w-lg text-sm text-gray-500">{description}</p>
      {action ? <div className="mt-5">{action}</div> : null}
    </div>
  );
}
