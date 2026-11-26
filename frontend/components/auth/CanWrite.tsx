"use client";

import { useAuth } from "./AuthProvider";

export function useCanWrite(): boolean {
  const { user } = useAuth();
  return user?.role === "admin" || user?.role === "manager";
}

export default function CanWrite({ children }: { children: React.ReactNode }) {
  return useCanWrite() ? children : null;
}
