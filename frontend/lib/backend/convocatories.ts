import {
  Convocatory,
  ConvocatoryPayload,
  ConvocatoryStatus,
  ConvocatoryAcademicRequirement,
  ConvocatoryDocumentRequirement,
} from "@/types";

export interface BackendCall {
  id: number;
  title: string;
  description: string;
  requirements: string;
  unit: string;
  publicationDate: string;
  deadline: string;
  state: string;
  callCode: string;
  subjectCode: string | null;
  subjectName: string;
  minimumProfessionalExperienceMonths: number;
  minimumTeachingExperienceMonths: number;
  higherEducationDiplomaRequired: boolean;
  cvFormatVersion: string | null;
  subjectPlanFormatVersion: string | null;
  academicRequirements: Array<Omit<ConvocatoryAcademicRequirement, "id"> & { id: number }>;
  documentRequirements: Array<Omit<ConvocatoryDocumentRequirement, "id"> & { id: number }>;
  departmentId: number | null;
  subjectId: number | null;
}

export interface BackendCallPayload {
  title: string;
  description: string;
  requirements: string;
  unit: string;
  publicationDate: string;
  deadline: string;
  state: ConvocatoryStatus;
  callCode: string;
  subjectCode: string;
  subjectName: string;
  minimumProfessionalExperienceMonths: number;
  minimumTeachingExperienceMonths: number;
  higherEducationDiplomaRequired: boolean;
  cvFormatVersion: string;
  subjectPlanFormatVersion: string;
  academicRequirements: ConvocatoryAcademicRequirement[];
  documentRequirements: ConvocatoryDocumentRequirement[];
  departmentId: number | null;
  subjectId: number | null;
}

function toConvocatoryStatus(value: string): ConvocatoryStatus {
  const normalized = value.toLowerCase();
  if (normalized === "draft" || normalized === "open" || normalized === "closed") {
    return normalized;
  }
  throw new Error(`El backend devolvió un estado de convocatoria desconocido: ${value}`);
}

export function toFrontendConvocatory(call: BackendCall): Convocatory {
  return {
    id: String(call.id),
    title: call.title,
    description: call.description,
    requirements: call.requirements,
    unit: call.unit,
    publicationDate: call.publicationDate,
    deadline: call.deadline,
    status: toConvocatoryStatus(call.state),
    callCode: call.callCode,
    subjectCode: call.subjectCode ?? "",
    subjectName: call.subjectName,
    minimumProfessionalExperienceMonths: call.minimumProfessionalExperienceMonths,
    minimumTeachingExperienceMonths: call.minimumTeachingExperienceMonths,
    higherEducationDiplomaRequired: call.higherEducationDiplomaRequired,
    cvFormatVersion: call.cvFormatVersion ?? "",
    subjectPlanFormatVersion: call.subjectPlanFormatVersion ?? "",
    academicRequirements: (call.academicRequirements ?? []).map((item) => ({
      ...item,
      id: String(item.id),
    })),
    documentRequirements: (call.documentRequirements ?? []).map((item) => ({
      ...item,
      id: String(item.id),
      formatVersion: item.formatVersion ?? "",
    })),
    departmentId: call.departmentId == null ? "" : String(call.departmentId),
    subjectId: call.subjectId == null ? "" : String(call.subjectId),
  };
}

export function toBackendCallPayload(payload: ConvocatoryPayload): BackendCallPayload {
  return {
    title: payload.title.trim(),
    description: payload.description.trim(),
    requirements: payload.requirements.trim(),
    unit: payload.unit.trim(),
    publicationDate: payload.publicationDate,
    deadline: payload.deadline,
    state: payload.status,
    callCode: payload.callCode.trim(),
    subjectCode: payload.subjectCode.trim(),
    subjectName: payload.subjectName.trim(),
    minimumProfessionalExperienceMonths: payload.minimumProfessionalExperienceMonths,
    minimumTeachingExperienceMonths: payload.minimumTeachingExperienceMonths,
    higherEducationDiplomaRequired: payload.higherEducationDiplomaRequired,
    cvFormatVersion: payload.cvFormatVersion.trim(),
    subjectPlanFormatVersion: payload.subjectPlanFormatVersion.trim(),
    academicRequirements: payload.academicRequirements.map(({ id: _id, ...item }) => ({
      ...item,
      description: item.description.trim(),
    })),
    documentRequirements: payload.documentRequirements.map(({ id: _id, ...item }) => ({
      ...item,
      label: item.label.trim(),
      formatVersion: item.formatVersion.trim(),
    })),
    departmentId: payload.departmentId ? Number(payload.departmentId) : null,
    subjectId: payload.subjectId ? Number(payload.subjectId) : null,
  };
}
