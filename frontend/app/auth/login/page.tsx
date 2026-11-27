"use client";

import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { InputField, Button } from "@/components/ui";
import { LoginPayload, AuthResponse } from "@/types";
import { useAuth } from "@/components/auth/AuthProvider";

export default function LoginPage() {
  const router = useRouter();
  const { user, ready, setSession } = useAuth();
  const [form, setForm] = useState<LoginPayload>({ email: "", password: "" });
  const [errors, setErrors] = useState<Partial<LoginPayload>>({});
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  useEffect(() => {
    if (ready && user) router.replace("/home/candidates");
  }, [ready, router, user]);

  function validate(): boolean {
    const next: Partial<LoginPayload> = {};
    if (!form.email) next.email = "El correo o usuario es requerido";
    if (!form.password) next.password = "La contraseña es requerida";
    setErrors(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit(event?: FormEvent<HTMLFormElement>) {
    event?.preventDefault();
    if (!validate()) return;
    setLoading(true);
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(form),
      });
      const data = (await res.json()) as AuthResponse & {
        message?: string;
        field?: keyof LoginPayload;
      };
      if (!res.ok) {
        const field = data.field === "password" ? "password" : "email";
        setErrors({ [field]: data.message ?? "No fue posible ingresar." });
        return;
      }
      setSession(data);
      window.location.assign("/home/candidates");
    } catch (error) {
      setErrors({
        email:
          error instanceof Error
            ? error.message
            : "Error al iniciar sesión. Intente nuevamente.",
      });
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-100 p-4">
      <div
        className="w-full max-w-3xl flex rounded-2xl overflow-hidden shadow-2xl"
        style={{ minHeight: 480 }}
      >
        {/* Left: Form panel */}
        <form className="flex-1 bg-white flex flex-col justify-center px-10 py-12 gap-6" onSubmit={handleSubmit}>
          <div>
            <h1 className="text-2xl font-bold text-gray-900 mb-1">
              Bienvenido de vuelta
            </h1>
            <p className="text-sm text-gray-400">
              Ingresa tus credenciales para continuar
            </p>
          </div>

          <div className="flex flex-col gap-4">
            <InputField
              label="Correo o usuario"
              type="text"
              autoComplete="username"
              placeholder="Ingresa tu correo o usuario"
              value={form.email}
              onChange={(e) =>
                setForm((f) => ({ ...f, email: e.target.value }))
              }
              error={errors.email}
            />
            <InputField
              label="Contraseña"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              placeholder="Ingresa tu Contraseña"
              value={form.password}
              onChange={(e) =>
                setForm((f) => ({ ...f, password: e.target.value }))
              }
              error={errors.password}
              endAdornment={
                <button
                  type="button"
                  aria-label={showPassword ? "Ocultar contraseña" : "Mostrar contraseña"}
                  aria-pressed={showPassword}
                  onClick={() => setShowPassword((visible) => !visible)}
                  className="rounded-md p-1 text-gray-400 transition-colors hover:text-[var(--ucb-purple)] focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/30"
                >
                  <PasswordVisibilityIcon visible={showPassword} />
                </button>
              }
            />
          </div>

          <Button type="submit" fullWidth loading={loading}>
            Ingresar
          </Button>

          <p className="text-center text-xs text-gray-400">
            <Link
              href="/auth/forgot-password"
              className="text-[var(--ucb-purple)] font-semibold hover:underline"
            >
              ¿Olvidaste tu contraseña?
            </Link>
          </p>

        </form>

        {/* Right: Brand panel */}
        <BrandPanel />
      </div>
    </div>
  );
}

function PasswordVisibilityIcon({ visible }: { visible: boolean }) {
  return visible ? (
    <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" aria-hidden="true">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M3 3l18 18M10.6 10.7a2 2 0 002.7 2.7M9.9 4.2A10.8 10.8 0 0112 4c5.5 0 9 5 9 5a17.8 17.8 0 01-3.1 3.7M6.6 6.6C4.4 8 3 10 3 10s3.5 5 9 5c1 0 2-.2 2.9-.5" />
    </svg>
  ) : (
    <svg className="h-4 w-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" aria-hidden="true">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={1.8} d="M3 12s3.5-5 9-5 9 5 9 5-3.5 5-9 5-9-5-9-5z" />
      <circle cx="12" cy="12" r="2.5" strokeWidth={1.8} />
    </svg>
  );
}

function BrandPanel() {
  return (
    <div
      className="w-56 flex-shrink-0 flex items-center justify-center relative overflow-hidden"
      style={{
        background: "linear-gradient(160deg, #3b1f8c 0%, #1a1a2e 100%)",
      }}
    >
      <div className="absolute -top-16 -right-16 w-48 h-48 rounded-full bg-white/5" />
      <div className="absolute -bottom-12 -left-12 w-40 h-40 rounded-full bg-white/5" />
      <div className="relative z-10 flex flex-col items-center gap-3">
        <div className="w-24 h-24 rounded-full border-4 border-[var(--ucb-yellow)] bg-[var(--ucb-purple-light)] flex items-center justify-center shadow-xl">
          <span className="text-white font-black text-xl tracking-tight">
            UCB
          </span>
        </div>
        <p className="text-white/60 text-xs text-center font-medium px-4 leading-relaxed">
          Universidad Católica Boliviana
        </p>
      </div>
    </div>
  );
}
