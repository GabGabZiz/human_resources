"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "./AuthProvider";
import { User } from "@/types";

export default function RequireAuth({
  children,
  allowedRoles,
}: {
  children: React.ReactNode;
  allowedRoles?: User["role"][];
}) {
  const router = useRouter();
  const { user, ready } = useAuth();

  useEffect(() => {
    if (ready && !user) router.replace("/auth/login");
    else if (ready && user && allowedRoles && !allowedRoles.includes(user.role)) {
      router.replace("/home/candidates?accessDenied=true");
    }
  }, [allowedRoles, ready, user, router]);

  const hasRequiredRole = !allowedRoles || (user && allowedRoles.includes(user.role));

  if (!ready || !user || !hasRequiredRole) {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center">
        <div className="flex items-center gap-3 text-sm text-gray-500">
          <span className="h-5 w-5 animate-spin rounded-full border-2 border-gray-200 border-t-[var(--ucb-purple)]" />
          Verificando permisos...
        </div>
      </div>
    );
  }

  return children;
}
