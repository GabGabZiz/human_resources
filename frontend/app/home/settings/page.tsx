"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { AppShell } from "@/components/layout";
import SettingsForm from "@/components/settings/SettingsForm";
import { SettingsData, SettingsResponse, User } from "@/types";

const DEFAULT_SETTINGS: SettingsData = {
  companyName: "",
  defaultRole: "viewer",
  sessionTimeoutMinutes: 30,
  allowSelfRegistration: false,
  emailNotifications: false,
  requireTwoFactor: false,
};

// ─── Main Page ─────────────────────────────────────────────────────────────────
export default function SettingsPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [settings, setSettings] = useState<SettingsData>(DEFAULT_SETTINGS);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);

  // Load user from localStorage — like reading the session badge at the door
  useEffect(() => {
    const stored = localStorage.getItem("user");
    if (!stored) {
      router.push("/auth/login");
      return;
    }
    setUser(JSON.parse(stored));
  }, [router]);

  // Fetch settings from mock endpoint on mount
  useEffect(() => {
    async function load() {
      try {
        const res = await fetch("/api/settings");
        const data: SettingsResponse = await res.json();
        setSettings(data.settings);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  async function handleSave() {
    setSaving(true);
    setSaved(false);
    try {
      await fetch("/api/settings", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(settings),
      });
      setSaved(true);
      setTimeout(() => setSaved(false), 1800);
    } finally {
      setSaving(false);
    }
  }

  if (!user) return null;

  return (
    <AppShell user={user}>
      {/* Page header */}
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900 tracking-tight">
          Ajustes
        </h1>
      </div>

      {loading ? (
        <div className="flex items-center justify-center py-20 text-gray-400 text-sm">
          Cargando ajustes...
        </div>
      ) : (
        <SettingsForm
          settings={settings}
          onChange={setSettings}
          onSave={handleSave}
          saving={saving}
          saved={saved}
        />
      )}
    </AppShell>
  );
}
