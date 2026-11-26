"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";
import { AuthResponse, User } from "@/types";

interface AuthContextValue {
  user: User | null;
  token: string | null;
  ready: boolean;
  setSession: (session: AuthResponse) => void;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export default function AuthProvider({
  children,
}: {
  children: React.ReactNode;
}) {
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    let active = true;
    const refreshSession = () => {
      void fetch("/api/auth/me", { cache: "no-store" })
        .then(async (response) => response.ok ? (await response.json()) as { user: User | null } : null)
        .then((session) => {
          if (!active) return;
          setUser(session?.user ?? null);
          setToken(session ? "cookie" : null);
        })
        .catch(() => {
          if (active) {
            setUser(null);
            setToken(null);
          }
        })
        .finally(() => { if (active) setReady(true); });
    };
    refreshSession();
    window.addEventListener("focus", refreshSession);
    return () => {
      active = false;
      window.removeEventListener("focus", refreshSession);
    };
  }, []);

  const setSession = useCallback((session: AuthResponse) => {
    setToken(session.token);
    setUser(session.user);
  }, []);

  const logout = useCallback(() => {
    void fetch("/api/auth/logout", { method: "POST" });
    setToken(null);
    setUser(null);
  }, []);

  const value = useMemo(
    () => ({ user, token, ready, setSession, logout }),
    [user, token, ready, setSession, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth debe utilizarse dentro de AuthProvider");
  }
  return context;
}
