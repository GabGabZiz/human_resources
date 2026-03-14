"use client";

import React from "react";

interface InputFieldProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label: string;
  error?: string;
}

// Think of InputField as a labeled box — it always shows what goes inside it (label)
// and can turn red if something's wrong (error)
export default function InputField({
  label,
  error,
  id,
  className = "",
  ...props
}: InputFieldProps) {
  const inputId = id ?? label.toLowerCase().replace(/\s+/g, "-");

  return (
    <div className="flex flex-col gap-1 w-full">
      <label
        htmlFor={inputId}
        className="text-xs font-semibold text-gray-600 tracking-wide uppercase"
      >
        {label}
      </label>
      <input
        id={inputId}
        className={`
          w-full px-3 py-2.5 rounded-lg border text-sm
          bg-white text-gray-800 placeholder-gray-400
          border-gray-200 focus:border-[var(--ucb-purple)] focus:ring-2
          focus:ring-[var(--ucb-purple)]/20 focus:outline-none
          transition-all duration-200
          ${error ? "border-red-400 focus:border-red-400 focus:ring-red-400/20" : ""}
          ${className}
        `}
        {...props}
      />
      {error && (
        <p className="text-xs text-red-500 mt-0.5">{error}</p>
      )}
    </div>
  );
}
