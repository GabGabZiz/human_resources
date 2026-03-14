"use client";

// FilterButton is like a sieve handle — click it to choose what to strain out
interface FilterButtonProps {
  onClick?: () => void;
  label?: string;
}

export default function FilterButton({
  onClick,
  label = "Filtrar por...",
}: FilterButtonProps) {
  return (
    <button
      onClick={onClick}
      className="
        inline-flex items-center gap-2 px-4 py-2.5
        text-sm text-gray-500 font-medium
        border border-gray-200 rounded-lg bg-white
        hover:bg-gray-50 hover:border-gray-300
        transition-all duration-200 cursor-pointer
      "
    >
      {/* Funnel icon */}
      <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeWidth={2}
          d="M3 4h18M7 8h10M11 12h2M9 16h6"
        />
      </svg>
      {label}
    </button>
  );
}
