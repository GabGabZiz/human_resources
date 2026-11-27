"use client";

import { useState } from "react";
import { Button, FormValidationSummary, InputField, SelectField, TextareaField } from "@/components/ui";
import type { SelectOption } from "@/components/ui";
import { formatDateForApi, getPastDateLimit } from "@/lib/dates";
import {
  FieldErrors,
  focusFirstInvalidField,
  hasFieldErrors,
  isValidDocumentNumber,
  isValidEmail,
  isValidPhone,
} from "@/lib/validation";
import { Candidate, CandidateUpdatePayload } from "@/types";

const DOCUMENT_TYPE_OPTIONS: SelectOption[] = [
  { value: "CI", label: "Cédula de identidad" },
  { value: "CI_EXTRANJERO", label: "Cédula de extranjero" },
  { value: "RUN", label: "RUN" },
  { value: "PASAPORTE", label: "Pasaporte" },
];

const DOCUMENT_ISSUED_IN_OPTIONS: SelectOption[] = [
  { value: "LP", label: "LP — La Paz" },
  { value: "CB", label: "CB — Cochabamba" },
  { value: "SC", label: "SC — Santa Cruz" },
  { value: "OR", label: "OR — Oruro" },
  { value: "PT", label: "PT — Potosí" },
  { value: "CH", label: "CH — Chuquisaca" },
  { value: "TJ", label: "TJ — Tarija" },
  { value: "BE", label: "BE — Beni" },
  { value: "PD", label: "PD — Pando" },
  { value: "EXTRANJERO", label: "Extranjero" },
];

const GENDER_OPTIONS: SelectOption[] = [
  { value: "F", label: "Femenino" },
  { value: "M", label: "Masculino" },
  { value: "OTRO", label: "Otro" },
  { value: "NO_ESPECIFICADO", label: "Prefiere no indicar" },
];

const MARITAL_STATUS_OPTIONS: SelectOption[] = [
  { value: "SOLTERO", label: "Soltera/o" },
  { value: "CASADO", label: "Casada/o" },
  { value: "DIVORCIADO", label: "Divorciada/o" },
  { value: "VIUDO", label: "Viuda/o" },
  { value: "UNION_LIBRE", label: "Unión libre" },
];

const NATIONALITY_OPTIONS: SelectOption[] = [
  { value: "Boliviana", label: "Boliviana" },
  { value: "Argentina", label: "Argentina" },
  { value: "Brasileña", label: "Brasileña" },
  { value: "Chilena", label: "Chilena" },
  { value: "Colombiana", label: "Colombiana" },
  { value: "Ecuatoriana", label: "Ecuatoriana" },
  { value: "Paraguaya", label: "Paraguaya" },
  { value: "Peruana", label: "Peruana" },
  { value: "Uruguaya", label: "Uruguaya" },
  { value: "Venezolana", label: "Venezolana" },
  { value: "Mexicana", label: "Mexicana" },
  { value: "Española", label: "Española" },
  { value: "Estadounidense", label: "Estadounidense" },
  { value: "Otra", label: "Otra" },
];

const AVAILABILITY_OPTIONS: SelectOption[] = [
  { value: "immediate", label: "Inmediata" },
  { value: "fifteen_days", label: "Dentro de 15 días" },
  { value: "thirty_days", label: "Dentro de 30 días" },
  { value: "not_specified", label: "No especificada" },
];

function includeCurrentOption(options: SelectOption[], currentValue: string): SelectOption[] {
  const normalizedValue = currentValue.trim();
  if (!normalizedValue || options.some((option) => option.value === normalizedValue)) {
    return options;
  }
  return [{ value: normalizedValue, label: `${normalizedValue} (valor actual)` }, ...options];
}

export const EMPTY_CANDIDATE_PAYLOAD: CandidateUpdatePayload = {
  names: "",
  firstLastName: "",
  secondLastName: "",
  marriedLastName: "",
  documentType: "CI",
  documentNumber: "",
  documentIssuedIn: "",
  birthdate: "",
  gender: "",
  maritalStatus: "",
  email: "",
  cellphone: "",
  homeTelephone: "",
  nationality: "Boliviana",
  birthPlace: "",
  address: "",
  zone: "",
  pensionFund: "",
  availability: "not_specified",
  availableFrom: "",
};

export function candidateToPayload(candidate: Candidate): CandidateUpdatePayload {
  const personal = candidate.personalData;
  return {
    names: personal?.names ?? candidate.name,
    firstLastName: personal?.firstLastName ?? "",
    secondLastName: personal?.secondLastName ?? "",
    marriedLastName: personal?.marriedLastName ?? "",
    documentType: personal?.documentType ?? "CI",
    documentNumber: candidate.documentNumber,
    documentIssuedIn: personal?.documentIssuedIn ?? "",
    birthdate: personal?.birthdate
      ? formatDateForApi(personal.birthdate)
      : "",
    gender: personal?.gender ?? "",
    maritalStatus: personal?.maritalStatus ?? "",
    email: candidate.email,
    cellphone: personal?.cellphone ?? candidate.phone,
    homeTelephone: personal?.homeTelephone ?? "",
    nationality: personal?.nationality ?? "",
    birthPlace: personal?.birthPlace ?? "",
    address: candidate.address,
    zone: personal?.zone ?? "",
    pensionFund: personal?.pensionFund ?? "",
    availability: candidate.availability ?? "not_specified",
    availableFrom: candidate.availableFrom ?? "",
  };
}

interface CandidateFormProps {
  initialValue: CandidateUpdatePayload;
  saving: boolean;
  submitLabel: string;
  onCancel: () => void;
  onSubmit: (payload: CandidateUpdatePayload) => Promise<void>;
}

type CandidateField = keyof CandidateUpdatePayload;

function validateCandidate(
  form: CandidateUpdatePayload,
  maximumBirthdate: string,
): FieldErrors<CandidateField> {
  const errors: FieldErrors<CandidateField> = {};
  if (!form.names.trim()) errors.names = "Ingresa los nombres del candidato.";
  if (!form.firstLastName.trim()) errors.firstLastName = "Ingresa el primer apellido.";
  if (!form.documentType.trim()) errors.documentType = "Selecciona el tipo de documento.";
  if (!form.documentNumber.trim()) errors.documentNumber = "Ingresa el número de documento.";
  else if (!isValidDocumentNumber(form.documentNumber)) {
    errors.documentNumber = "El documento debe tener entre 3 y 50 caracteres válidos.";
  }
  if (!form.birthdate) errors.birthdate = "Ingresa la fecha de nacimiento.";
  else if (form.birthdate > maximumBirthdate) errors.birthdate = "La fecha de nacimiento debe ser anterior a hoy.";
  if (form.email.trim() && !isValidEmail(form.email)) errors.email = "Ingresa un correo válido, por ejemplo nombre@dominio.com.";
  if (form.cellphone.trim() && !isValidPhone(form.cellphone)) errors.cellphone = "Ingresa un celular válido, usando solo números, espacios, +, - o paréntesis.";
  if (form.homeTelephone.trim() && !isValidPhone(form.homeTelephone)) errors.homeTelephone = "Ingresa un teléfono válido, usando solo números, espacios, +, - o paréntesis.";
  return errors;
}

function candidateWarnings(form: CandidateUpdatePayload): string[] {
  const warnings: string[] = [];
  if (!form.email.trim() && !form.cellphone.trim()) warnings.push("No se registró correo ni celular; podría ser difícil contactar al candidato.");
  if (form.documentType === "CI" && !form.documentIssuedIn.trim()) warnings.push("La cédula no tiene un lugar de expedición registrado.");
  if (form.marriedLastName.trim() && form.maritalStatus !== "CASADO") warnings.push("Existe apellido de casada/o, pero el estado civil no está marcado como casada/o.");
  return warnings;
}

export default function CandidateForm({
  initialValue,
  saving,
  submitLabel,
  onCancel,
  onSubmit,
}: CandidateFormProps) {
  const [form, setForm] = useState<CandidateUpdatePayload>(() => ({
    ...initialValue,
  }));
  const [maximumBirthdate] = useState(() => getPastDateLimit());
  const [submitAttempted, setSubmitAttempted] = useState(false);
  const [warningsConfirmed, setWarningsConfirmed] = useState(false);
  const validationErrors = validateCandidate(form, maximumBirthdate);
  const warnings = candidateWarnings(form);
  const visibleErrors: FieldErrors<CandidateField> = submitAttempted ? validationErrors : {};
  const setField = (field: keyof CandidateUpdatePayload, value: string) => {
    setForm((current) => ({ ...current, [field]: value }));
    setWarningsConfirmed(false);
  };

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitAttempted(true);
    if (hasFieldErrors(validationErrors)) {
      focusFirstInvalidField(validationErrors);
      return;
    }
    if (warnings.length > 0 && !warningsConfirmed) return;
    const normalized = Object.fromEntries(
      Object.entries(form).map(([key, value]) => [key, value.trim()]),
    ) as unknown as CandidateUpdatePayload;
    await onSubmit(normalized);
  }

  return (
    <form
      onSubmit={(event) => void submit(event)}
      className="space-y-3"
      noValidate
    >
      <FormValidationSummary errors={visibleErrors} />
      <div className="candidate-form-grid">
        <InputField name="names" label="Nombres" required maxLength={150} value={form.names} error={visibleErrors.names} onChange={(event) => setField("names", event.target.value)} />
        <InputField name="firstLastName" label="Primer apellido" required maxLength={100} value={form.firstLastName} error={visibleErrors.firstLastName} onChange={(event) => setField("firstLastName", event.target.value)} />
        <InputField name="secondLastName" label="Segundo apellido" maxLength={100} value={form.secondLastName} onChange={(event) => setField("secondLastName", event.target.value)} />
        <InputField name="marriedLastName" label="Apellido de casada/o" maxLength={100} value={form.marriedLastName} onChange={(event) => setField("marriedLastName", event.target.value)} />
        <SelectField name="documentType" label="Tipo de documento" required error={visibleErrors.documentType} options={includeCurrentOption(DOCUMENT_TYPE_OPTIONS, form.documentType)} value={form.documentType} onChange={(event) => setField("documentType", event.target.value)} />
        <InputField name="documentNumber" label="Número de documento" required maxLength={50} value={form.documentNumber} error={visibleErrors.documentNumber} onChange={(event) => setField("documentNumber", event.target.value)} />
        <SelectField name="documentIssuedIn" label="Expedido en" placeholder="Seleccionar" options={includeCurrentOption(DOCUMENT_ISSUED_IN_OPTIONS, form.documentIssuedIn)} value={form.documentIssuedIn} onChange={(event) => setField("documentIssuedIn", event.target.value)} />
        <InputField name="birthdate" label="Fecha de nacimiento" type="date" required max={maximumBirthdate} value={form.birthdate} error={visibleErrors.birthdate} onChange={(event) => setField("birthdate", event.target.value)} />
        <SelectField name="gender" label="Género" placeholder="Seleccionar" options={includeCurrentOption(GENDER_OPTIONS, form.gender)} value={form.gender} onChange={(event) => setField("gender", event.target.value)} />
        <SelectField name="maritalStatus" label="Estado civil" placeholder="Seleccionar" options={includeCurrentOption(MARITAL_STATUS_OPTIONS, form.maritalStatus)} value={form.maritalStatus} onChange={(event) => setField("maritalStatus", event.target.value)} />
        <InputField name="email" label="Correo" type="email" maxLength={254} value={form.email} error={visibleErrors.email} onChange={(event) => setField("email", event.target.value)} />
        <InputField name="cellphone" label="Celular" maxLength={30} value={form.cellphone} error={visibleErrors.cellphone} onChange={(event) => setField("cellphone", event.target.value)} />
        <InputField name="homeTelephone" label="Teléfono de domicilio" maxLength={30} value={form.homeTelephone} error={visibleErrors.homeTelephone} onChange={(event) => setField("homeTelephone", event.target.value)} />
        <SelectField name="nationality" label="Nacionalidad" placeholder="Seleccionar" options={includeCurrentOption(NATIONALITY_OPTIONS, form.nationality)} value={form.nationality} onChange={(event) => setField("nationality", event.target.value)} />
        <InputField name="birthPlace" label="Lugar de nacimiento" maxLength={150} value={form.birthPlace} onChange={(event) => setField("birthPlace", event.target.value)} />
        <InputField name="zone" label="Zona" maxLength={100} value={form.zone} onChange={(event) => setField("zone", event.target.value)} />
        <SelectField name="availability" label="Disponibilidad" options={AVAILABILITY_OPTIONS} value={form.availability} onChange={(event) => setField("availability", event.target.value)} />
        <InputField name="availableFrom" label="Disponible desde" type="date" value={form.availableFrom} onChange={(event) => setField("availableFrom", event.target.value)} />
        <div className="candidate-form-span-2">
          <TextareaField name="address" label="Dirección" maxLength={255} value={form.address} onChange={(event) => setField("address", event.target.value)} />
        </div>
        <div className="candidate-form-span-2">
          <InputField name="pensionFund" label="Fondo de pensiones" maxLength={100} value={form.pensionFund} onChange={(event) => setField("pensionFund", event.target.value)} />
        </div>
      </div>
      {submitAttempted && warnings.length > 0 ? (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-amber-900">
          <p className="text-sm font-semibold">Advertencias de coherencia</p>
          <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">{warnings.map((warning) => <li key={warning}>{warning}</li>)}</ul>
          <label className="mt-3 flex items-start gap-2 text-sm font-medium">
            <input type="checkbox" checked={warningsConfirmed} onChange={(event) => setWarningsConfirmed(event.target.checked)} className="mt-1 accent-[var(--ucb-purple)]" />
            Confirmo que revisé estas advertencias y deseo guardar de todos modos.
          </label>
        </div>
      ) : null}
      <div className="sticky bottom-0 flex justify-end gap-3 border-t border-gray-100 bg-white pt-3">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>
          Cancelar
        </Button>
        <Button type="submit" loading={saving} disabled={saving || (submitAttempted && (hasFieldErrors(validationErrors) || (warnings.length > 0 && !warningsConfirmed)))}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}
