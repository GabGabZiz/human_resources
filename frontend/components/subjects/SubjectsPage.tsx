"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import { useCanWrite } from "@/components/auth/CanWrite";
import { AppShell } from "@/components/layout";
import {
  ActionMenu,
  Button,
  Column,
  ConfirmDialog,
  DataTable,
  EmptyState,
  ErrorState,
  InputField,
  Modal,
  Pagination,
  SearchBar,
  TableSkeleton,
  Toast,
  ToastMessage,
} from "@/components/ui";
import { AcademicDepartmentOption, AcademicSubjectOption } from "@/types";

type Editor = "new" | AcademicSubjectOption | null;
type FormState = { departmentId: string; code: string; name: string };
const PAGE_SIZE = 8;

async function readJson<T>(response: Response): Promise<T> {
  const body = await response.json() as T & { message?: string };
  if (!response.ok) throw new Error(body.message ?? "La operación no pudo completarse.");
  return body;
}

export default function SubjectsPage() {
  return (
    <RequireAuth>
      <SubjectsContent />
    </RequireAuth>
  );
}

function SubjectsContent() {
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [departments, setDepartments] = useState<AcademicDepartmentOption[]>([]);
  const [departmentId, setDepartmentId] = useState("");
  const [subjects, setSubjects] = useState<AcademicSubjectOption[]>([]);
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [editor, setEditor] = useState<Editor>(null);
  const [deleteTarget, setDeleteTarget] = useState<AcademicSubjectOption | null>(null);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  const loadDepartments = useCallback(async () => {
    setLoading(true);
    setLoadError("");
    try {
      const response = await fetch("/api/convocatory-catalogs/departments", { cache: "no-store" });
      const data = await readJson<{ options: Array<{ id: number; code: string; name: string }> }>(response);
      setDepartments(data.options.map((item) => ({ ...item, id: String(item.id) })));
    } catch (error) {
      setLoadError(error instanceof Error ? error.message : "No fue posible cargar las carreras.");
    } finally {
      setLoading(false);
    }
  }, []);

  const loadSubjects = useCallback(async (selectedDepartmentId: string) => {
    if (!selectedDepartmentId) {
      setSubjects([]);
      setLoadError("");
      setLoading(false);
      return;
    }
    setLoading(true);
    setLoadError("");
    try {
      const response = await fetch(`/api/convocatory-catalogs/subjects?departmentId=${encodeURIComponent(selectedDepartmentId)}`, { cache: "no-store" });
      const data = await readJson<{ options: Array<{ id: number; departmentId: number; code: string; name: string }> }>(response);
      setSubjects(data.options.map((item) => ({
        ...item,
        id: String(item.id),
        departmentId: String(item.departmentId),
      })));
    } catch (error) {
      setLoadError(error instanceof Error ? error.message : "No fue posible cargar las asignaturas.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { void loadDepartments(); }, [loadDepartments]);
  useEffect(() => { void loadSubjects(departmentId); }, [departmentId, loadSubjects]);

  const visibleSubjects = useMemo(() => {
    const term = search.trim().toLocaleLowerCase("es");
    if (!term) return subjects;
    return subjects.filter((item) =>
      item.code.toLocaleLowerCase("es").includes(term)
      || item.name.toLocaleLowerCase("es").includes(term),
    );
  }, [search, subjects]);

  const pagedSubjects = useMemo(
    () => visibleSubjects.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE),
    [page, visibleSubjects],
  );

  useEffect(() => {
    const lastPage = Math.max(1, Math.ceil(visibleSubjects.length / PAGE_SIZE));
    if (page > lastPage) setPage(lastPage);
  }, [page, visibleSubjects.length]);

  async function saveSubject(form: FormState) {
    setSaving(true);
    try {
      const editing = editor && editor !== "new" ? editor : null;
      const response = await fetch(
        editing ? `/api/convocatory-catalogs/subjects/${editing.id}` : "/api/convocatory-catalogs/subjects",
        {
          method: editing ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            departmentId: Number(form.departmentId),
            code: form.code.trim(),
            name: form.name.trim(),
          }),
        },
      );
      await readJson<{ subject: AcademicSubjectOption }>(response);
      setEditor(null);
      setDepartmentId(form.departmentId);
      await loadSubjects(form.departmentId);
      setToast({ type: "success", text: editing ? "Asignatura actualizada." : "Asignatura creada." });
    } catch (error) {
      setToast({ type: "error", text: error instanceof Error ? error.message : "No fue posible guardar la asignatura." });
    } finally {
      setSaving(false);
    }
  }

  async function deleteSubject() {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      const response = await fetch(`/api/convocatory-catalogs/subjects/${deleteTarget.id}`, { method: "DELETE" });
      await readJson<{ success: boolean }>(response);
      setSubjects((current) => current.filter((item) => item.id !== deleteTarget.id));
      setDeleteTarget(null);
      setToast({ type: "success", text: "Asignatura eliminada." });
    } catch (error) {
      setToast({ type: "error", text: error instanceof Error ? error.message : "No fue posible eliminar la asignatura." });
    } finally {
      setSaving(false);
    }
  }

  const columns: Column<AcademicSubjectOption>[] = [
    { key: "code", header: "Código", width: "180px", render: (row) => <span className="font-semibold text-gray-900">{row.code}</span> },
    { key: "name", header: "Asignatura", render: (row) => <span>{row.name}</span> },
    {
      key: "department",
      header: "Carrera",
      render: (row) => <span className="text-gray-500">{departments.find((item) => item.id === row.departmentId)?.name ?? "—"}</span>,
    },
    ...(canWrite ? [{
      key: "__actions__",
      header: "Acciones",
      width: "90px",
      render: (row) => (
        <div className="flex justify-end">
          <ActionMenu actions={[
            { label: "Editar", onClick: () => setEditor(row) },
            { label: "Eliminar", onClick: () => setDeleteTarget(row), danger: true },
          ]} />
        </div>
      ),
    } as Column<AcademicSubjectOption>] : []),
  ];

  if (!user) return null;

  return (
    <AppShell user={user} pageTitle="Gestión de asignaturas">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-7xl">
        <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-gray-900">Asignaturas</h1>
            <p className="mt-1 text-sm text-gray-500">Administra las asignaturas disponibles para cada departamento o carrera.</p>
          </div>
          {canWrite ? <Button onClick={() => setEditor("new")} disabled={departments.length === 0}>
            <span aria-hidden="true" className="text-lg leading-none">+</span>
            Nueva asignatura
          </Button> : null}
        </div>

        <section className="mb-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm">
          <div className="grid grid-cols-1 gap-3 lg:grid-cols-[minmax(260px,320px)_1fr_auto]">
            <select
              aria-label="Filtrar por carrera"
              value={departmentId}
              onChange={(event) => {
                setDepartmentId(event.target.value);
                setSearch("");
                setPage(1);
              }}
              className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-600 outline-none focus:border-[var(--ucb-purple)] focus:ring-2 focus:ring-[var(--ucb-purple)]/20"
            >
              <option value="">Selecciona una carrera</option>
              {departments.map((item) => <option key={item.id} value={item.id}>{item.code} · {item.name}</option>)}
            </select>
            <SearchBar
              value={search}
              onChange={(value) => { setSearch(value); setPage(1); }}
              placeholder="Buscar por código o nombre..."
            />
            <Button
              variant="ghost"
              onClick={() => { setDepartmentId(""); setSearch(""); setPage(1); }}
              disabled={!departmentId && !search}
            >
              Limpiar
            </Button>
          </div>
          <p className="mt-3 text-xs text-gray-400">
            {departmentId
              ? `${visibleSubjects.length} resultado${visibleSubjects.length === 1 ? "" : "s"}`
              : "Selecciona una carrera para consultar sus asignaturas."}
          </p>
        </section>

        {loading ? <TableSkeleton rows={5} /> : null}
        {!loading && loadError ? (
          <ErrorState
            message={loadError}
            onRetry={() => void (departmentId ? loadSubjects(departmentId) : loadDepartments())}
          />
        ) : null}
        {!loading && !loadError && !departmentId ? (
          <EmptyState
            title="Selecciona una carrera"
            description="Elige una carrera en los filtros para consultar y administrar sus asignaturas."
          />
        ) : null}
        {!loading && !loadError && departmentId && subjects.length === 0 ? (
          <EmptyState
            title="Esta carrera todavía no tiene asignaturas"
            description="No existen asignaturas registradas para esta carrera."
            action={canWrite ? <Button onClick={() => setEditor("new")}>Nueva asignatura</Button> : undefined}
          />
        ) : null}
        {!loading && !loadError && departmentId && subjects.length > 0 ? (
          <>
            <DataTable
              columns={columns}
              rows={pagedSubjects}
              keyField="id"
              rowOffset={(page - 1) * PAGE_SIZE}
              emptyMessage={departmentId ? "No hay asignaturas que coincidan con los filtros." : "Selecciona una carrera para ver sus asignaturas."}
            />
            <Pagination page={page} pageSize={PAGE_SIZE} total={visibleSubjects.length} onPageChange={setPage} />
          </>
        ) : null}

        {canWrite && editor ? (
          <SubjectEditor
            key={editor === "new" ? `new-${departmentId}` : editor.id}
            editor={editor}
            departments={departments}
            defaultDepartmentId={departmentId}
            saving={saving}
            onClose={() => !saving && setEditor(null)}
            onSave={saveSubject}
          />
        ) : null}
        {canWrite ? <ConfirmDialog
          open={deleteTarget !== null}
          title="Eliminar asignatura"
          message={`Se eliminará “${deleteTarget?.name ?? ""}”. No podrá eliminarse si ya está vinculada a una convocatoria.`}
          confirmLabel="Eliminar"
          danger
          loading={saving}
          onClose={() => !saving && setDeleteTarget(null)}
          onConfirm={deleteSubject}
        /> : null}
      </div>
    </AppShell>
  );
}

function SubjectEditor({ editor, departments, defaultDepartmentId, saving, onClose, onSave }: { editor: Exclude<Editor, null>; departments: AcademicDepartmentOption[]; defaultDepartmentId: string; saving: boolean; onClose: () => void; onSave: (form: FormState) => Promise<void> }) {
  const [form, setForm] = useState<FormState>(() => editor === "new"
    ? { departmentId: defaultDepartmentId || departments[0]?.id || "", code: "", name: "" }
    : { departmentId: editor.departmentId, code: editor.code, name: editor.name });
  const [errors, setErrors] = useState<Partial<Record<keyof FormState, string>>>({});

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    const next: Partial<Record<keyof FormState, string>> = {};
    if (!form.departmentId) next.departmentId = "Selecciona una carrera.";
    if (!form.code.trim()) next.code = "El código es obligatorio.";
    if (!form.name.trim()) next.name = "El nombre es obligatorio.";
    setErrors(next);
    if (Object.keys(next).length > 0) return;
    await onSave(form);
  }

  return (
    <Modal open title={editor === "new" ? "Nueva asignatura" : "Editar asignatura"} description="La asignatura quedará disponible al crear convocatorias." onClose={onClose} size="md">
      <form onSubmit={submit} className="space-y-4" noValidate>
        <label className="flex flex-col gap-1">
          <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">Departamento / carrera *</span>
          <select value={form.departmentId} onChange={(event) => { setForm((current) => ({ ...current, departmentId: event.target.value })); setErrors((current) => ({ ...current, departmentId: undefined })); }} className={`rounded-lg border bg-white px-3 py-2.5 text-sm outline-none ${errors.departmentId ? "border-red-400" : "border-gray-200 focus:border-[var(--ucb-purple)]"}`}>
            <option value="">Selecciona una carrera</option>
            {departments.map((item) => <option key={item.id} value={item.id}>{item.code} · {item.name}</option>)}
          </select>
          {errors.departmentId ? <span className="text-xs text-red-600">{errors.departmentId}</span> : null}
        </label>
        <InputField label="Código" maxLength={50} required value={form.code} error={errors.code} placeholder="Ej. SIS-310" onChange={(event) => { setForm((current) => ({ ...current, code: event.target.value.toUpperCase() })); setErrors((current) => ({ ...current, code: undefined })); }} />
        <InputField label="Nombre de la asignatura" maxLength={200} required value={form.name} error={errors.name} placeholder="Ej. Ingeniería de Software" onChange={(event) => { setForm((current) => ({ ...current, name: event.target.value })); setErrors((current) => ({ ...current, name: undefined })); }} />
        <div className="flex justify-end gap-3 border-t border-gray-100 pt-5">
          <Button type="button" variant="ghost" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>{editor === "new" ? "Crear asignatura" : "Guardar cambios"}</Button>
        </div>
      </form>
    </Modal>
  );
}
