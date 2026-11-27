"use client";

import React, { useId, useLayoutEffect, useRef } from "react";

interface TextareaFieldProps extends React.TextareaHTMLAttributes<HTMLTextAreaElement> {
  label: string;
  error?: string;
  labelAdornment?: React.ReactNode;
}

function resizeTextarea(element: HTMLTextAreaElement | null) {
  if (!element) return;
  element.style.height = "auto";
  element.style.height = `${element.scrollHeight}px`;
}

export default function TextareaField({
  label,
  error,
  id,
  className = "",
  labelAdornment,
  rows = 1,
  value,
  onChange,
  ...props
}: TextareaFieldProps) {
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const generatedId = useId();
  const textareaId = id ?? generatedId;
  const errorId = `${textareaId}-error`;

  useLayoutEffect(() => {
    resizeTextarea(textareaRef.current);
  }, [value]);

  return (
    <div className="flex w-full flex-col gap-1">
      <label
        htmlFor={textareaId}
        className="flex items-center justify-between gap-2 text-xs font-semibold uppercase tracking-wide text-gray-600"
      >
        <span>{label}</span>
        {labelAdornment}
      </label>
      <textarea
        {...props}
        ref={textareaRef}
        id={textareaId}
        rows={rows}
        value={value}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? errorId : props["aria-describedby"]}
        onChange={(event) => {
          resizeTextarea(event.currentTarget);
          onChange?.(event);
        }}
        className={`w-full resize-none overflow-hidden rounded-lg border bg-white px-3 py-2.5 text-sm leading-5 text-gray-800 placeholder-gray-400 transition-all duration-200 focus:border-[var(--ucb-purple)] focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/20 ${error ? "border-red-400 focus:border-red-400 focus:ring-red-400/20" : "border-gray-200"} ${className}`}
      />
      {error ? <p id={errorId} className="mt-0.5 text-xs text-red-600">{error}</p> : null}
    </div>
  );
}
