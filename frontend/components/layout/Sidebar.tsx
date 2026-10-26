"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/components/auth/AuthProvider";

// Each nav item: label shown + the route it links to + optional icon name
interface NavItem {
  label: string;
  href: string;
  icon: React.ReactNode;
}

// Nav sections group related items under a heading — like chapters in a book
interface NavSection {
  heading?: string;
  items: NavItem[];
}

// Icons are inline SVGs — no icon library needed, keeping deps lean
const icons = {
  convocatoria: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2"
      />
    </svg>
  ),
  candidatos: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M17 20h5v-2a4 4 0 00-5-3.87M9 20H4v-2a4 4 0 015-3.87m6-4.13a4 4 0 11-8 0 4 4 0 018 0z"
      />
    </svg>
  ),
  postulacion: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"
      />
    </svg>
  ),
  hojas: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M8 7v8a2 2 0 002 2h6M8 7V5a2 2 0 012-2h4.586a1 1 0 01.707.293l4.414 4.414a1 1 0 01.293.707V15a2 2 0 01-2 2h-2M8 7H6a2 2 0 00-2 2v10a2 2 0 002 2h8a2 2 0 002-2v-2"
      />
    </svg>
  ),
  dashboard: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <rect
        x="3"
        y="3"
        width="7"
        height="7"
        rx="1"
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
      />
      <rect
        x="14"
        y="3"
        width="7"
        height="7"
        rx="1"
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
      />
      <rect
        x="3"
        y="14"
        width="7"
        height="7"
        rx="1"
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
      />
      <rect
        x="14"
        y="14"
        width="7"
        height="7"
        rx="1"
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
      />
    </svg>
  ),
  resumen: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z"
      />
    </svg>
  ),
  ternas: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 012-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10"
      />
    </svg>
  ),
  control: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z"
      />
    </svg>
  ),
  logs: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M4 6h16M4 10h16M4 14h16M4 18h7"
      />
    </svg>
  ),
  retention: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M6 3h12M6 21h12M8 3v4a4 4 0 001.172 2.828L12 12.657l2.828-2.829A4 4 0 0016 7V3M8 21v-4a4 4 0 011.172-2.828L12 11.343l2.828 2.829A4 4 0 0116 17v4"
      />
    </svg>
  ),
  /*   ajustes: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.065 2.572c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.572 1.065c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.065-2.572c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z"
      />
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M15 12a3 3 0 11-6 0 3 3 0 016 0z"
      />
    </svg>
  ), */
  help: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M8.228 9c.549-1.165 2.03-2 3.772-2 2.21 0 4 1.343 4 3 0 1.4-1.278 2.575-3.006 2.907-.542.104-.994.54-.994 1.093m0 3h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
      />
    </svg>
  ),
  logout: (
    <svg
      className="w-4 h-4"
      fill="none"
      stroke="currentColor"
      viewBox="0 0 24 24"
    >
      <path
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth={1.8}
        d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"
      />
    </svg>
  ),
};

const NAV_SECTIONS: NavSection[] = [
  {
    heading: "Recursos",
    items: [
      {
        label: "Convocatoria",
        href: "/home/convocatory",
        icon: icons.convocatoria,
      },
      {
        label: "Candidatos",
        href: "/home/candidates",
        icon: icons.candidatos,
      },
      {
        label: "Postulaciones",
        href: "/home/postulations",
        icon: icons.postulacion,
      },
      {
        label: "Hojas de Vida",
        href: "/home/resumes",
        icon: icons.hojas,
      },
    ],
  },
  {
    heading: "Dashboard",
    items: [
      {
        label: "Resumen",
        href: "/home/dashboard/overview",
        icon: icons.resumen,
      },
      {
        label: "Evaluación y ranking",
        href: "/home/evaluations",
        icon: icons.dashboard,
      },
      {
        label: "Creación de Ternas",
        href: "/home/trios/create",
        icon: icons.hojas,
      },
      { label: "Ternas", href: "/home/trios", icon: icons.ternas },
    ],
  },
  {
    heading: "Ajustes y Seguridad",
    items: [
      {
        label: "Control de Acceso",
        href: "/home/access-management",
        icon: icons.control,
      },
      { label: "Auditoría", href: "/home/audit", icon: icons.logs },
      { label: "Retención", href: "/home/retention", icon: icons.retention },
      /* { label: "Ajustes", href: "/home/settings", icon: icons.ajustes }, */
    ],
  },
];

const BOTTOM_ITEMS = [
  { label: "Ayuda", href: "/dashboard/ayuda", icon: icons.help },
];

export default function Sidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { logout } = useAuth();

  function handleLogout() {
    logout();
    router.replace("/auth/login");
  }

  return (
    <aside
      className="fixed left-0 top-0 h-full flex flex-col bg-white border-r border-gray-100 z-10"
      style={{ width: "var(--sidebar-width, 210px)" }}
    >
      {/* Logo area */}
      <div className="flex items-center gap-2.5 px-4 py-4 border-b border-gray-100">
        {/* UCB emblem placeholder — replace with actual <Image> in production */}
        <div className="w-8 h-8 rounded-lg bg-[var(--ucb-purple)] flex items-center justify-center flex-shrink-0">
          <span className="text-white text-xs font-bold">UCB</span>
        </div>
        <span className="font-bold text-gray-800 text-sm tracking-tight">
          UCB
        </span>
      </div>

      {/* Scrollable nav */}
      <nav className="flex-1 overflow-y-auto py-3 px-2">
        {NAV_SECTIONS.map((section) => (
          <div key={section.heading} className="mb-4">
            {section.heading && (
              <p className="px-3 mb-1 text-[10px] font-bold text-gray-400 uppercase tracking-widest">
                {section.heading}
              </p>
            )}
            {section.items.map((item) => {
              const active = pathname === item.href;
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className={`
                    flex items-center gap-2.5 px-3 py-2 rounded-lg mb-0.5
                    text-sm font-medium transition-all duration-150
                    ${
                      active
                        ? "bg-[var(--ucb-purple)] text-white shadow-sm"
                        : "text-gray-600 hover:bg-gray-100 hover:text-gray-900"
                    }
                  `}
                >
                  <span className={active ? "text-white" : "text-gray-400"}>
                    {item.icon}
                  </span>
                  {item.label}
                </Link>
              );
            })}
          </div>
        ))}
      </nav>

      {/* Bottom fixed items */}
      <div className="border-t border-gray-100 py-2 px-2">
        {BOTTOM_ITEMS.map((item) => (
          <Link
            key={item.href}
            href={item.href}
            className="flex items-center gap-2.5 px-3 py-2 rounded-lg text-sm font-medium text-gray-500 hover:bg-gray-100 hover:text-gray-800 transition-all duration-150"
          >
            <span className="text-gray-400">{item.icon}</span>
            {item.label}
          </Link>
        ))}
        <button
          type="button"
          onClick={handleLogout}
          className="w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-sm font-medium text-gray-500 hover:bg-gray-100 hover:text-gray-800 transition-all duration-150"
        >
          <span className="text-gray-400">{icons.logout}</span>
          Cerrar sesión
        </button>
      </div>
    </aside>
  );
}
