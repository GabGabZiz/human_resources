"use client";

import React from "react";

export interface SelectOption {
  value: string;
  label: string;
}

interface SelectFieldProps extends React.SelectHTMLAttributes<HTMLSelectElement> {
  label: string;
  options: SelectOption[];
  placeholder?: string;
  error?: string;
}

export default function SelectField({
  label,
  options,
  placeholder,
  error,
  id,
  className = "",
  ...props
}: SelectFieldProps) {
  const selectId = id ?? label.toLowerCase().replace(/\s+/g, "-");
  const errorId = `${selectId}-error`;

  return (
    <div className="flex w-full flex-col gap-1">
      <label
        htmlFor={selectId}
        className="text-xs font-semibold uppercase tracking-wide text-gray-600"
      >
        {label}
      </label>
      <select
        id={selectId}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? errorId : props["aria-describedby"]}
        className={`w-full rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 transition-all duration-200 focus:border-[var(--ucb-purple)] focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/20 ${error ? "border-red-400 focus:border-red-400 focus:ring-red-400/20" : ""} ${className}`}
        {...props}
      >
        {placeholder !== undefined ? <option value="">{placeholder}</option> : null}
        {options.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
      {error ? <p id={errorId} className="mt-0.5 text-xs text-red-600">{error}</p> : null}
    </div>
  );
}
