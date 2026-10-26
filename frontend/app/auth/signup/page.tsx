"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { InputField, Button, Divider } from "@/components/ui";
import { SignUpPayload, AuthResponse } from "@/types";
import { useAuth } from "@/components/auth/AuthProvider";

export default function SignUpPage() {
  const router = useRouter();
  const { setSession } = useAuth();
  const [form, setForm] = useState<SignUpPayload>({
    fullName: "",
    email: "",
    password: "",
  });
  const [errors, setErrors] = useState<Partial<SignUpPayload>>({});
  const [loading, setLoading] = useState(false);

  function validate(): boolean {
    const next: Partial<SignUpPayload> = {};
    if (!form.fullName) next.fullName = "El nombre es requerido";
    if (!form.email) next.email = "El correo es requerido";
    if (!form.password || form.password.length < 6)
      next.password = "Mínimo 6 caracteres";
    setErrors(next);
    return Object.keys(next).length === 0;
  }

  async function handleSubmit() {
    if (!validate()) return;
    setLoading(true);
    try {
      const res = await fetch("/api/auth/signup", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(form),
      });
      const data = (await res.json()) as AuthResponse & { message?: string };
      if (!res.ok) throw new Error(data.message ?? "No fue posible crear la cuenta.");
      setSession(data);
      router.push("/home/candidates");
    } catch (error) {
      setErrors({
        email:
          error instanceof Error
            ? error.message
            : "Error al crear cuenta. Intente nuevamente.",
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
        {/* Left: Brand panel */}
        <BrandPanel />

        {/* Right: Form panel */}
        <div className="flex-1 bg-white flex flex-col justify-center px-10 py-12 gap-6">
          <div>
            <h1 className="text-2xl font-bold text-gray-900 mb-1">
              Bienvenido
            </h1>
            <p className="text-sm text-gray-400">
              Crea tu cuenta para comenzar
            </p>
          </div>

          <div className="flex flex-col gap-4">
            <InputField
              label="Nombre Completo"
              type="text"
              placeholder="Ingresa tu Nombre Completo"
              value={form.fullName}
              onChange={(e) =>
                setForm((f) => ({ ...f, fullName: e.target.value }))
              }
              error={errors.fullName}
            />
            <InputField
              label="Correo"
              type="email"
              placeholder="Ingresa tu correo"
              value={form.email}
              onChange={(e) =>
                setForm((f) => ({ ...f, email: e.target.value }))
              }
              error={errors.email}
            />
            <InputField
              label="Contraseña"
              type="password"
              placeholder="Ingresa tu Contraseña"
              value={form.password}
              onChange={(e) =>
                setForm((f) => ({ ...f, password: e.target.value }))
              }
              error={errors.password}
            />
          </div>

          <Button fullWidth loading={loading} onClick={handleSubmit}>
            Crea tu Cuenta
          </Button>

          <p className="text-center text-xs text-gray-400">
            ¿Ya tienes una cuenta?{" "}
            <Link
              href="/auth/login"
              className="text-[var(--ucb-purple)] font-semibold hover:underline"
            >
              Ingresar
            </Link>
          </p>

          <Divider />

          <button
            disabled
            className="flex items-center justify-center gap-3 w-full py-2.5 px-4 rounded-lg border border-gray-200 text-sm text-gray-500 font-medium opacity-60 cursor-not-allowed"
          >
            <GoogleIcon />
            Ingresa con Google
          </button>
        </div>
      </div>
    </div>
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

function GoogleIcon() {
  return (
    <svg className="w-4 h-4" viewBox="0 0 24 24">
      <path
        fill="#4285F4"
        d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
      />
      <path
        fill="#34A853"
        d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
      />
      <path
        fill="#FBBC05"
        d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"
      />
      <path
        fill="#EA4335"
        d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
      />
    </svg>
  );
}
