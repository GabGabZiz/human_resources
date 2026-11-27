"use client";

import { User } from "@/types";

interface TopBarProps {
  user: User;
  title?: string;
}

const ROLE_LABELS: Record<User["role"], string> = {
  admin: "Administrador",
  manager: "Gestor de reclutamiento",
  viewer: "Visualizador",
};

// TopBar is like the masthead of a newspaper — always at the top, tells you who's in charge
export default function TopBar({ user, title }: TopBarProps) {
  return (
    <header
      className="fixed top-0 right-0 h-14 bg-white border-b border-gray-100 z-10 flex items-center justify-between px-6"
      style={{ left: "var(--sidebar-width, 210px)" }}
    >
      {/* Left: page title (optional) */}
      <div className="text-sm font-semibold text-gray-700">{title ?? ""}</div>

      {/* Right: icons + user info */}
      <div className="flex items-center gap-4">
        {/* Mail icon */}
        <button className="text-gray-400 hover:text-gray-600 transition-colors cursor-pointer" aria-label="Correos">
          <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M3 8l7.89 5.26a2 2 0 002.22 0L21 8M5 19h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z" />
          </svg>
        </button>

        {/* Bell icon */}
        <button className="text-gray-400 hover:text-gray-600 transition-colors cursor-pointer relative" aria-label="Notificaciones">
          <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9" />
          </svg>
          {/* Notification dot */}
          <span className="absolute top-0 right-0 w-1.5 h-1.5 bg-red-500 rounded-full" />
        </button>

        {/* Vertical separator */}
        <div className="h-6 w-px bg-gray-200" />

        {/* Authenticated user information */}
        <div className="min-w-0 text-right leading-tight">
          <p className="truncate text-sm font-semibold text-gray-800">
            {user.fullName || user.email}
          </p>
          <p className="mt-0.5 truncate text-[10px] font-semibold uppercase tracking-wider text-gray-400">
            {ROLE_LABELS[user.role]} · {user.email}
          </p>
        </div>
      </div>
    </header>
  );
}
