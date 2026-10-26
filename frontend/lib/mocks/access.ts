import { Access, AccessResponse, RoleDefinition, RolePreview, UploadResponse } from "@/types";

// Seeded access list — mirrors a role administration table
export const MOCK_ACCESS: Access[] = [
  {
    id: "acc-001",
    fullName: "Gabriela Zulema Britta Zizold",
    email: "gabriela.zizold@ucb.edu.bo",
    role: "admin",
    active: true,
    lastAccess: "2026-03-13T08:45:00.000Z",
  },
  {
    id: "acc-002",
    fullName: "Emilia Celia Prado Nunez",
    email: "emilia.prado@ucb.edu.bo",
    role: "manager",
    active: true,
    lastAccess: "2026-03-13T09:12:00.000Z",
  },
  {
    id: "acc-003",
    fullName: "Juan Carlos Lopez Martinez",
    email: "juan.lopez@ucb.edu.bo",
    role: "viewer",
    active: false,
    lastAccess: "2026-03-11T17:35:00.000Z",
  },
  {
    id: "acc-004",
    fullName: "Maria Elena Garcia Flores",
    email: "maria.garcia@ucb.edu.bo",
    role: "manager",
    active: true,
    lastAccess: "2026-03-12T14:05:00.000Z",
  },
];

export function mockGetAccess(): AccessResponse {
  return {
    access: MOCK_ACCESS,
    total: MOCK_ACCESS.length,
  };
}

export const ROLE_DEFINITIONS: RoleDefinition[] = [
  { role: "admin", label: "Administrador", description: "Configuración, seguridad y operación completa.", permissions: ["Gestionar convocatorias", "Gestionar candidatos", "Evaluar postulaciones", "Crear y revisar ternas", "Administrar usuarios y roles", "Consultar auditoría", "Gestionar retención"] },
  { role: "manager", label: "Gestor", description: "Operación de procesos de selección y decisiones.", permissions: ["Gestionar convocatorias", "Gestionar candidatos", "Evaluar postulaciones", "Crear y revisar ternas", "Consultar auditoría"] },
  { role: "viewer", label: "Visualizador", description: "Consulta de información sin acciones de modificación.", permissions: ["Consultar convocatorias", "Consultar candidatos", "Consultar postulaciones", "Consultar ternas"] },
];

export function mockGetRolePreview(userId: string, nextRole: Access["role"]): RolePreview | undefined {
  const access = MOCK_ACCESS.find((item) => item.id === userId);
  const current = ROLE_DEFINITIONS.find((item) => item.role === access?.role);
  const next = ROLE_DEFINITIONS.find((item) => item.role === nextRole);
  if (!access || !current || !next) return undefined;
  return {
    currentRole: access.role,
    nextRole,
    gained: next.permissions.filter((permission) => !current.permissions.includes(permission)),
    lost: current.permissions.filter((permission) => !next.permissions.includes(permission)),
    retained: next.permissions.filter((permission) => current.permissions.includes(permission)),
  };
}

export function mockUpdateAccess(id: string, updates: Partial<Pick<Access, "role" | "active">>): Access | undefined {
  const access = MOCK_ACCESS.find((item) => item.id === id);
  if (!access) return undefined;
  const changesAdminRole = updates.role !== undefined && updates.role !== "admin";
  const deactivatesAdmin = updates.active === false;
  const removesActiveAdmin = access.role === "admin" && access.active && (changesAdminRole || deactivatesAdmin);
  if (removesActiveAdmin) {
    const otherAdmins = MOCK_ACCESS.filter((item) => item.id !== id && item.role === "admin" && item.active);
    if (otherAdmins.length === 0) throw new Error("No se puede desactivar ni cambiar el rol del último administrador activo.");
  }
  if (updates.role !== undefined) access.role = updates.role;
  if (updates.active !== undefined) access.active = updates.active;
  return access;
}

export function mockUploadDocument(_file: unknown): UploadResponse {
  // Simulate a successful upload — no real file is stored
  return { success: true, message: "Documento subido correctamente." };
}
