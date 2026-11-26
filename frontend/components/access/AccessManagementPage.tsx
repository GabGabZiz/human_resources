"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { AppShell } from "@/components/layout";
import { ActionMenu, Button, Column, ConfirmDialog, DataTable, EmptyState, ErrorState, InputField, Modal, SearchBar, TableSkeleton, Toast, ToastMessage } from "@/components/ui";
import { Access, AccessResponse, RoleDefinition, RolePreview } from "@/types";

const ROLE_LABELS: Record<Access["role"], string> = { admin: "Administrador", manager: "Gestor", viewer: "Visualizador" };

export default function AccessManagementPage() { return <RequireAuth allowedRoles={["admin"]}><AccessManagementContent /></RequireAuth>; }

function AccessManagementContent() {
  const { user } = useAuth();
  const [accessRows, setAccessRows] = useState<Access[]>([]);
  const [roles, setRoles] = useState<RoleDefinition[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState<"all" | Access["role"]>("all");
  const [statusFilter, setStatusFilter] = useState<"all" | "active" | "inactive">("all");
  const [roleEditor, setRoleEditor] = useState<Access | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [statusEditor, setStatusEditor] = useState<Access | null>(null);
  const [deleteEditor, setDeleteEditor] = useState<Access | null>(null);
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const load = useCallback(async () => {
    setLoading(true); setError("");
    try {
      const [accessResponse, rolesResponse] = await Promise.all([fetch("/api/access", { cache: "no-store" }), fetch("/api/access/roles", { cache: "no-store" })]);
      const accessData = (await accessResponse.json()) as AccessResponse & { message?: string };
      const rolesData = (await rolesResponse.json()) as { roles?: RoleDefinition[]; message?: string };
      if (!accessResponse.ok || !rolesResponse.ok || !rolesData.roles) throw new Error(accessData.message ?? rolesData.message ?? "No fue posible cargar el control de acceso.");
      setAccessRows(accessData.access); setRoles(rolesData.roles);
    } catch (loadError) { setError(loadError instanceof Error ? loadError.message : "No fue posible cargar el control de acceso."); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { void load(); }, [load]);

  const filtered = useMemo(() => {
    const term = search.trim().toLocaleLowerCase("es");
    return accessRows.filter((item) => (roleFilter === "all" || item.role === roleFilter) && (statusFilter === "all" || item.active === (statusFilter === "active")) && (!term || item.fullName.toLocaleLowerCase("es").includes(term) || item.email.toLocaleLowerCase("es").includes(term)));
  }, [accessRows, search, roleFilter, statusFilter]);

  async function updateAccess(target: Access, updates: Partial<Pick<Access, "role" | "active">>, message: string) {
    setSaving(true);
    try {
      const response = await fetch(`/api/access/${target.id}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ ...updates, actor: user?.fullName }) });
      const data = (await response.json()) as { access?: Access; message?: string };
      if (!response.ok || !data.access) throw new Error(data.message ?? "No fue posible actualizar el acceso.");
      setAccessRows((current) => current.map((item) => item.id === data.access!.id ? data.access! : item));
      setRoleEditor(null); setStatusEditor(null); setToast({ type: "success", text: message });
    } catch (saveError) { setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible actualizar el acceso." }); }
    finally { setSaving(false); }
  }

  async function createUser(payload: { firstName: string; lastName: string; username: string; email: string; password: string; role: Access["role"] }) {
    setSaving(true);
    try {
      const response = await fetch("/api/access", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
      const data = await response.json() as { access?: Access; message?: string };
      if (!response.ok || !data.access) throw new Error(data.message ?? "No fue posible crear el usuario.");
      setAccessRows((current) => [...current, data.access!]); setCreateOpen(false); setToast({ type: "success", text: "Usuario creado correctamente." });
    } catch (value) { setToast({ type: "error", text: value instanceof Error ? value.message : "No fue posible crear el usuario." }); }
    finally { setSaving(false); }
  }

  async function deleteUser(target: Access) {
    setSaving(true);
    try {
      const response = await fetch(`/api/access/${target.id}`, { method: "DELETE" });
      if (!response.ok) {
        const data = await response.json() as { message?: string };
        throw new Error(data.message ?? "No fue posible eliminar el usuario.");
      }
      setAccessRows((current) => current.filter((item) => item.id !== target.id));
      setDeleteEditor(null);
      setToast({ type: "success", text: "Usuario eliminado correctamente." });
    } catch (value) {
      setToast({ type: "error", text: value instanceof Error ? value.message : "No fue posible eliminar el usuario." });
    } finally {
      setSaving(false);
    }
  }

  const columns: Column<Access>[] = [
    { key: "fullName", header: "Usuario", width: "28%", render: (row) => <div><p className="font-semibold text-gray-900">{row.fullName}</p><p className="mt-1 text-xs text-gray-400">{row.email}</p></div> },
    { key: "role", header: "Rol", width: "150px", render: (row) => <span className="rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">{ROLE_LABELS[row.role]}</span> },
    { key: "active", header: "Estado", width: "120px", render: (row) => <span className={`rounded-full px-3 py-1 text-xs font-semibold ${row.active ? "bg-green-50 text-green-700" : "bg-gray-100 text-gray-600"}`}>{row.active ? "Activo" : "Inactivo"}</span> },
    { key: "lastAccess", header: "Último acceso", width: "190px", render: (row) => <span className="text-gray-500">{new Date(row.lastAccess).toLocaleString("es-BO")}</span> },
    { key: "__actions__", header: "", width: "60px", render: (row) => <div className="flex justify-end"><ActionMenu actions={[{ label: "Cambiar rol", onClick: () => setRoleEditor(row) }, { label: row.active ? "Desactivar usuario" : "Activar usuario", onClick: () => setStatusEditor(row), danger: row.active }, { label: "Eliminar usuario", onClick: () => setDeleteEditor(row), danger: true, disabled: row.id === user?.id }]} /></div> },
  ];

  if (!user) return null;
  if (user.role !== "admin") return <AppShell user={user} pageTitle="Control de acceso"><div className="rounded-2xl border border-amber-100 bg-white px-6 py-14 text-center shadow-sm"><div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-amber-50 text-xl text-amber-600">!</div><h1 className="mt-4 font-bold text-gray-900">Acceso restringido</h1><p className="mx-auto mt-2 max-w-md text-sm text-gray-500">Sólo los administradores pueden modificar usuarios y permisos.</p></div></AppShell>;
  return <AppShell user={user} pageTitle="Control de acceso"><Toast message={toast} onClose={() => setToast(null)} /><div className="mx-auto max-w-7xl"><div className="mb-6 flex items-center justify-between gap-4"><div><h1 className="text-2xl font-bold text-gray-900">Control de acceso</h1><p className="mt-1 text-sm text-gray-500">Administra roles y estados sin dejar al sistema sin un administrador activo.</p></div><Button onClick={() => setCreateOpen(true)}>+ Nuevo usuario</Button></div><section className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm"><div className="grid grid-cols-1 gap-3 lg:grid-cols-[1fr_190px_170px_auto]"><SearchBar value={search} onChange={setSearch} placeholder="Buscar por nombre o correo..." /><select value={roleFilter} onChange={(event) => setRoleFilter(event.target.value as typeof roleFilter)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"><option value="all">Todos los roles</option><option value="admin">Administrador</option><option value="manager">Gestor</option><option value="viewer">Visualizador</option></select><select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value as typeof statusFilter)} className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600"><option value="all">Todos los estados</option><option value="active">Activos</option><option value="inactive">Inactivos</option></select><Button variant="ghost" onClick={() => { setSearch(""); setRoleFilter("all"); setStatusFilter("all"); }}>Limpiar</Button></div></section>{loading ? <TableSkeleton rows={5} /> : null}{!loading && error ? <ErrorState message={error} onRetry={load} /> : null}{!loading && !error && accessRows.length === 0 ? <EmptyState title="Sin usuarios" description="No hay usuarios registrados en el sistema." action={<Button onClick={() => setCreateOpen(true)}>Crear usuario</Button>} /> : null}{!loading && !error && accessRows.length > 0 ? <DataTable columns={columns} rows={filtered} keyField="id" emptyMessage="No hay usuarios que coincidan con los filtros." /> : null}</div>{createOpen ? <CreateUserModal saving={saving} onClose={() => setCreateOpen(false)} onSave={createUser} /> : null}{roleEditor ? <RoleEditor userAccess={roleEditor} roles={roles} saving={saving} onClose={() => setRoleEditor(null)} onSave={(role) => void updateAccess(roleEditor, { role }, "Rol actualizado correctamente.")} /> : null}<ConfirmDialog open={statusEditor !== null} title={statusEditor?.active ? "Desactivar usuario" : "Activar usuario"} message={statusEditor?.active ? `Se cerrará el acceso de ${statusEditor.fullName}. Si tiene una sesión abierta, el cambio deberá aplicarse al validar nuevamente sus permisos.` : `Se habilitará nuevamente el acceso de ${statusEditor?.fullName}.`} confirmLabel={statusEditor?.active ? "Desactivar" : "Activar"} danger={statusEditor?.active} loading={saving} onClose={() => !saving && setStatusEditor(null)} onConfirm={() => statusEditor && void updateAccess(statusEditor, { active: !statusEditor.active }, statusEditor.active ? "Usuario desactivado." : "Usuario activado.")} /><ConfirmDialog open={deleteEditor !== null} title="Eliminar usuario" message={`Se eliminará permanentemente la cuenta de ${deleteEditor?.fullName ?? "este usuario"}. Esta acción no se puede deshacer.`} confirmLabel="Eliminar" danger loading={saving} onClose={() => !saving && setDeleteEditor(null)} onConfirm={() => deleteEditor && void deleteUser(deleteEditor)} /></AppShell>;
}

function CreateUserModal({ saving, onClose, onSave }: { saving: boolean; onClose: () => void; onSave: (value: { firstName: string; lastName: string; username: string; email: string; password: string; role: Access["role"] }) => Promise<void> }) {
  const [form, setForm] = useState({ firstName: "", lastName: "", username: "", email: "", password: "", role: "viewer" as Access["role"] });
  return <Modal open title="Nuevo usuario" description="Sólo los administradores pueden crear cuentas." onClose={onClose} size="lg"><form className="grid grid-cols-1 gap-4 sm:grid-cols-2" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}><InputField label="Nombres" required value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} /><InputField label="Apellidos" required value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} /><InputField label="Usuario" required value={form.username} onChange={(event) => setForm({ ...form, username: event.target.value })} /><InputField label="Correo" type="email" required value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} /><InputField label="Contraseña temporal" type="password" required minLength={8} value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} /><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase text-gray-600">Rol</span><select className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm" value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value as Access["role"] })}><option value="viewer">Visualizador</option><option value="manager">Gestor</option><option value="admin">Administrador</option></select></label><div className="flex justify-end gap-3 border-t border-gray-100 pt-5 sm:col-span-2"><Button type="button" variant="ghost" onClick={onClose}>Cancelar</Button><Button type="submit" loading={saving}>Crear usuario</Button></div></form></Modal>;
}

function RoleEditor({ userAccess, roles, saving, onClose, onSave }: { userAccess: Access; roles: RoleDefinition[]; saving: boolean; onClose: () => void; onSave: (role: Access["role"]) => void }) {
  const [role, setRole] = useState<Access["role"]>(userAccess.role);
  const [preview, setPreview] = useState<RolePreview | null>(null);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const [previewError, setPreviewError] = useState("");
  async function changeRole(value: Access["role"]) { setRole(value); setPreview(null); setPreviewError(""); if (value === userAccess.role) return; setLoadingPreview(true); try { const response = await fetch(`/api/access/${userAccess.id}/role-preview`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ role: value }) }); const data = (await response.json()) as { preview?: RolePreview; message?: string }; if (!response.ok || !data.preview) throw new Error(data.message ?? "No fue posible comparar los permisos."); setPreview(data.preview); } catch (error) { setPreviewError(error instanceof Error ? error.message : "No fue posible comparar los permisos."); } finally { setLoadingPreview(false); } }
  const selectedRole = roles.find((item) => item.role === role);
  return <Modal open title={`Cambiar rol de ${userAccess.fullName}`} description="Revisa los permisos antes de confirmar el cambio." onClose={() => !saving && onClose()} size="lg"><div className="space-y-5"><label className="flex flex-col gap-1"><span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Nuevo rol</span><select value={role} onChange={(event) => void changeRole(event.target.value as Access["role"])} className="rounded-lg border border-gray-200 px-3 py-2.5 text-sm">{roles.map((item) => <option key={item.role} value={item.role}>{item.label}</option>)}</select></label>{selectedRole ? <p className="rounded-xl bg-gray-50 p-3 text-sm text-gray-500">{selectedRole.description}</p> : null}{loadingPreview ? <p className="py-6 text-center text-sm text-gray-400">Comparando permisos...</p> : null}{previewError ? <p className="rounded-xl border border-red-100 bg-red-50 p-3 text-sm text-red-700">{previewError}</p> : null}{preview ? <div className="grid grid-cols-1 gap-4 sm:grid-cols-2"><PermissionList title="Permisos ganados" items={preview.gained} tone="gain" empty="No obtiene permisos adicionales." /><PermissionList title="Permisos perdidos" items={preview.lost} tone="loss" empty="No pierde permisos." /><div className="sm:col-span-2"><PermissionList title="Permisos conservados" items={preview.retained} tone="same" empty="No conserva permisos del rol anterior." /></div></div> : null}<div className="flex justify-end gap-3 border-t border-gray-100 pt-5"><Button variant="ghost" onClick={onClose} disabled={saving}>Cancelar</Button><Button onClick={() => onSave(role)} loading={saving} disabled={role === userAccess.role || loadingPreview || !preview}>Confirmar cambio</Button></div></div></Modal>;
}

function PermissionList({ title, items, tone, empty }: { title: string; items: string[]; tone: "gain" | "loss" | "same"; empty: string }) { const styles = { gain: "border-green-100 bg-green-50 text-green-700", loss: "border-red-100 bg-red-50 text-red-700", same: "border-gray-100 bg-gray-50 text-gray-600" }; return <section className={`rounded-xl border p-4 ${styles[tone]}`}><h3 className="text-sm font-bold">{title}</h3>{items.length ? <ul className="mt-3 space-y-2">{items.map((item) => <li key={item} className="text-xs">• {item}</li>)}</ul> : <p className="mt-3 text-xs opacity-75">{empty}</p>}</section>; }
