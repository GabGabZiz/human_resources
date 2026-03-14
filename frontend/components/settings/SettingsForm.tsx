import { Button } from "@/components/ui";
import { SettingsData } from "@/types";

type SettingsFormProps = {
  settings: SettingsData;
  onChange: (next: SettingsData) => void;
  onSave: () => void;
  saving: boolean;
  saved: boolean;
};

export default function SettingsForm({
  settings,
  onChange,
  onSave,
  saving,
  saved,
}: SettingsFormProps) {
  return (
    <div className="bg-white rounded-2xl border border-gray-200 shadow-sm p-6">
      <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
        <label className="flex flex-col gap-2">
          <span className="text-sm font-medium text-gray-700">Empresa</span>
          <input
            className="h-11 rounded-xl border border-gray-200 px-4 text-sm text-gray-800 focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/30"
            value={settings.companyName}
            onChange={(e) =>
              onChange({ ...settings, companyName: e.target.value })
            }
          />
        </label>

        <label className="flex flex-col gap-2">
          <span className="text-sm font-medium text-gray-700">
            Rol por defecto
          </span>
          <select
            className="h-11 rounded-xl border border-gray-200 px-4 text-sm text-gray-800 focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/30"
            value={settings.defaultRole}
            onChange={(e) =>
              onChange({
                ...settings,
                defaultRole: e.target.value as SettingsData["defaultRole"],
              })
            }
          >
            <option value="admin">Administrador</option>
            <option value="manager">Gestor</option>
            <option value="viewer">Visualizador</option>
          </select>
        </label>

        <label className="flex flex-col gap-2">
          <span className="text-sm font-medium text-gray-700">
            Tiempo de sesion (min)
          </span>
          <input
            type="number"
            min={5}
            className="h-11 rounded-xl border border-gray-200 px-4 text-sm text-gray-800 focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/30"
            value={settings.sessionTimeoutMinutes}
            onChange={(e) =>
              onChange({
                ...settings,
                sessionTimeoutMinutes: Number(e.target.value || 0),
              })
            }
          />
        </label>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mt-6">
        <label className="flex items-center gap-3 text-sm text-gray-700">
          <input
            type="checkbox"
            checked={settings.allowSelfRegistration}
            onChange={(e) =>
              onChange({ ...settings, allowSelfRegistration: e.target.checked })
            }
          />
          Permitir auto-registro de usuarios
        </label>

        <label className="flex items-center gap-3 text-sm text-gray-700">
          <input
            type="checkbox"
            checked={settings.emailNotifications}
            onChange={(e) =>
              onChange({ ...settings, emailNotifications: e.target.checked })
            }
          />
          Notificaciones por correo activas
        </label>

        <label className="flex items-center gap-3 text-sm text-gray-700">
          <input
            type="checkbox"
            checked={settings.requireTwoFactor}
            onChange={(e) =>
              onChange({ ...settings, requireTwoFactor: e.target.checked })
            }
          />
          Requerir autenticacion de dos factores
        </label>
      </div>

      <div className="mt-6 flex items-center gap-3">
        <Button onClick={onSave} loading={saving}>
          Guardar cambios
        </Button>
        {saved ? (
          <span className="text-sm font-medium text-green-600">
            Configuracion guardada correctamente.
          </span>
        ) : null}
      </div>
    </div>
  );
}
