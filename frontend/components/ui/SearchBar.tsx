"use client";

interface SearchBarProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
}

// SearchBar is the "filter funnel" — narrows down what the user sees in the table
export default function SearchBar({
  value,
  onChange,
  placeholder = "Buscar...",
}: SearchBarProps) {
  return (
    <div className="relative flex-1">
      {/* Magnifying glass icon */}
      <svg
        className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400"
        fill="none"
        stroke="currentColor"
        viewBox="0 0 24 24"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeWidth={2}
          d="M21 21l-4.35-4.35M17 11A6 6 0 1 1 5 11a6 6 0 0 1 12 0z"
        />
      </svg>
      <input
        type="text"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="
          w-full pl-9 pr-4 py-2.5 text-sm
          border border-gray-200 rounded-lg bg-white
          text-gray-700 placeholder-gray-400
          focus:outline-none focus:border-[var(--ucb-purple)]
          focus:ring-2 focus:ring-[var(--ucb-purple)]/20
          transition-all duration-200
        "
      />
    </div>
  );
}
