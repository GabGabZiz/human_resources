import {
  AcademicGrade,
  Affiliation,
  AuditActivity,
  CourseTaught,
  Distinction,
  CurrentJob,
  LanguageSkill,
  ProfessionalExperience,
  Publication,
  RelativeDeclaration,
  TeachingExperience,
  WorkReference,
  AcademicLevel,
  EducationType,
  AcademicClassificationStatus,
} from "@/types";

export interface BackendAcademicGrade {
  id: number;
  resumeId: number;
  title: string;
  institution: string;
  grade: string;
  graduationDate: string;
  academicLevel: AcademicLevel | null;
  educationType: EducationType;
  classificationStatus: AcademicClassificationStatus;
  classificationConfidence: number;
}

export interface BackendLanguageSkill {
  id: number;
  resumeId: number;
  languageName: string;
  readingLevel: string;
  writingLevel: string;
  speakingLevel: string;
}

export interface BackendCurrentJob {
  id: number;
  resumeId: number;
  employerName: string;
  positionTitle: string;
  officeTelephone: string;
  officeAddress: string;
  incorporationDate: string;
}

export interface BackendProfessionalExperience {
  id: number;
  resumeId: number;
  professionalStartDate: string | null;
  workPlace: string;
  positionTitle: string;
  startDate: string;
  endDate: string | null;
}

export interface BackendTeachingExperience {
  id: number;
  resumeId: number;
  teachingStartDate: string | null;
  ucbTeachingStartDate: string | null;
  subject: string;
  university: string;
  startDate: string;
  endDate: string | null;
}

export interface BackendCourseTaught {
  id: number;
  resumeId: number;
  title: string;
  institution: string;
  city: string;
  country: string;
}

export interface BackendPublication {
  id: number;
  resumeId: number;
  publicationTypeId: number;
  publicationType: string;
  title: string;
  publicationPlace: string;
  publicationDate: string;
}

export interface BackendDistinction {
  id: number;
  resumeId: number;
  distinctionClassId: number;
  distinctionClass: string;
  distinctionTypeId: number;
  distinctionType: string;
  organization: string;
  place: string;
  distinctionDate: string;
}

export interface BackendAffiliation {
  id: number;
  resumeId: number;
  institution: string;
  condition: string;
  date: string;
}

export interface BackendWorkReference {
  id: number;
  resumeId: number;
  fullName: string;
  positionTitle: string;
  institution: string;
  employmentRelationship: string;
  phone: string;
  email: string;
}

export interface BackendRelativeDeclaration {
  id: number;
  resumeId: number;
  fullName: string;
  positionTitle: string;
  entryYear: number | null;
}

export interface BackendAuditActivity {
  id: number;
  resumeId: number;
  auditTypeId: number;
  auditType: string;
  title: string;
  contractingOrganization: string;
  activityDate: string;
}

export function toAcademicGrade(value: BackendAcademicGrade): AcademicGrade {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toLanguageSkill(value: BackendLanguageSkill): LanguageSkill {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toCurrentJob(value: BackendCurrentJob): CurrentJob {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toProfessionalExperience(
  value: BackendProfessionalExperience,
): ProfessionalExperience {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toTeachingExperience(
  value: BackendTeachingExperience,
): TeachingExperience {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toCourseTaught(value: BackendCourseTaught): CourseTaught {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toPublication(value: BackendPublication): Publication {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
    publicationTypeId: String(value.publicationTypeId),
  };
}

export function toDistinction(value: BackendDistinction): Distinction {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
    distinctionClassId: String(value.distinctionClassId),
    distinctionTypeId: String(value.distinctionTypeId),
  };
}

export function toAffiliation(value: BackendAffiliation): Affiliation {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toWorkReference(value: BackendWorkReference): WorkReference {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toRelativeDeclaration(
  value: BackendRelativeDeclaration,
): RelativeDeclaration {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
  };
}

export function toAuditActivity(value: BackendAuditActivity): AuditActivity {
  return {
    ...value,
    id: String(value.id),
    resumeId: String(value.resumeId),
    auditTypeId: String(value.auditTypeId),
  };
}
