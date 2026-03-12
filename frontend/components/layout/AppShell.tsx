"use client";

import Sidebar from "./Sidebar";
import TopBar from "./TopBar";
import { User } from "@/types";

interface AppShellProps {
  user: User;
  pageTitle?: string;
  children: React.ReactNode;
}

// AppShell is like the frame of a house:
// - Sidebar = the load-bearing left wall (always there)
// - TopBar  = the roof edge (always visible)
// - children = the rooms you walk into (page-specific content)
export default function AppShell({ user, pageTitle, children }: AppShellProps) {
  return (
    <div className="min-h-screen bg-gray-50">
      <Sidebar />
      <TopBar user={user} title={pageTitle} />

      {/* Main content — offset by sidebar width and topbar height */}
      <main
        className="pt-14 min-h-screen"
        style={{ paddingLeft: "var(--sidebar-width, 210px)" }}
      >
        <div className="p-6">{children}</div>
      </main>
    </div>
  );
}
