export type ResumeImportValue = string | number | null;

export interface ResumeImportRecord {
  [field: string]: ResumeImportValue;
}

export interface ResumeImportPreview {
  personal: ResumeImportRecord | null;
  academicGrades: ResumeImportRecord[];
  languages: ResumeImportRecord[];
  currentJob: ResumeImportRecord | null;
  professionalExperiences: ResumeImportRecord[];
  teachingExperiences: ResumeImportRecord[];
  courses: ResumeImportRecord[];
  publications: ResumeImportRecord[];
  auditActivities: ResumeImportRecord[];
  distinctions: ResumeImportRecord[];
  affiliations: ResumeImportRecord[];
  workReferences: ResumeImportRecord[];
  relatives: ResumeImportRecord[];
  warnings: string[];
}

export interface OcrResumePage {
  number: number;
  fileName: string;
  confidence: number;
  rawOcrConfidence: number;
  templateAssisted: boolean;
  text: string;
  rawText: string;
}

export interface OcrResumePreview {
  preview: ResumeImportPreview;
  pages: OcrResumePage[];
  fieldConfidences: Record<string, number>;
  overallConfidence: number;
  rawOcrConfidence: number;
  templateAssisted: boolean;
  selectedSections: string[];
}

