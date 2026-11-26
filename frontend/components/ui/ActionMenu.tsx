"use client";

import { useState, useRef, useEffect } from "react";

interface Action {
  label: string;
  onClick: () => void;
  danger?: boolean;
  disabled?: boolean;
}

interface ActionMenuProps {
  actions: Action[];
}

// ActionMenu is like a Swiss Army knife per row — hidden until you need it
export default function ActionMenu({ actions }: ActionMenuProps) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  // Close when clicking outside — like a drawer that shuts when you look away
  useEffect(() => {
    function handleClick(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) {
        setOpen(false);
      }
    }
    document.addEventListener("mousedown", handleClick);
    return () => document.removeEventListener("mousedown", handleClick);
  }, []);

  return (
    <div className="relative" ref={ref}>
      <button
        onClick={() => setOpen((v) => !v)}
        className="
          w-7 h-7 rounded-full border border-gray-300
          flex items-center justify-center
          text-gray-400 hover:text-[var(--ucb-purple)]
          hover:border-[var(--ucb-purple)] transition-all duration-200
          cursor-pointer
        "
        aria-label="Acciones"
      >
        <svg className="w-4 h-4" fill="currentColor" viewBox="0 0 24 24">
          <circle cx="12" cy="5" r="1.5" />
          <circle cx="12" cy="12" r="1.5" />
          <circle cx="12" cy="19" r="1.5" />
        </svg>
      </button>

      {open && (
        <div className="
          absolute right-0 z-20 mt-1 w-44
          bg-white border border-gray-100 rounded-xl shadow-lg
          py-1 overflow-hidden
        ">
          {actions.map((action, i) => (
            <button
              key={i}
              disabled={action.disabled}
              onClick={() => { action.onClick(); setOpen(false); }}
              className={`
                w-full text-left px-4 py-2 text-sm
                transition-colors duration-150 cursor-pointer disabled:cursor-not-allowed disabled:opacity-40
                ${action.danger
                  ? "text-red-500 hover:bg-red-50"
                  : "text-gray-700 hover:bg-gray-50"}
              `}
            >
              {action.label}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
