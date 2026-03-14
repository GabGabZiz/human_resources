// ─── User ────────────────────────────────────────────────────────────────────
export interface User {
  id: string;
  fullName: string;
  email: string;
  role: "admin" | "manager" | "viewer";
  avatarUrl?: string;
}

// ─── Auth ─────────────────────────────────────────────────────────────────────
export interface SignUpPayload {
  fullName: string;
  email: string;
  password: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface AuthResponse {
  user: User;
  token: string;
}

// ─── Candidate ────────────────────────────────────────────────────────────────
export interface Candidate {
  id: string;
  name: string;
  documentNumber: string;
  address: string;
  phone: string;
  email: string;
}

export interface CandidatesResponse {
  candidates: Candidate[];
  total: number;
}
// ─── Convocatory ─────────────────────────────────────────────────────────────
export interface Convocatory {
  id: string;
  title: string;
  description: string;
  requirements: string;
  deadline: string; // ISO date string
}

export interface ConvocatoriesResponse {
  convocatories: Convocatory[];
  total: number;
}

// ─── Resume ───────────────────────────────────────────────────────────────────
export interface Resume {
  id: string;
  candidateName: string;
  fileName: string;
  uploadDate: string; // ISO date string
  status: "pending" | "reviewed" | "approved" | "rejected";
}

export interface ResumesResponse {
  resumes: Resume[];
  total: number;
}

// ─── Postulation ──────────────────────────────────────────────────────────────
export interface Postulation {
  id: string;
  candidateName: string;
  convocatoryTitle: string;
  applicationDate: string; // ISO date string
  status: "pending" | "in_review" | "approved" | "rejected";
}

export interface PostulationsResponse {
  postulations: Postulation[];
  total: number;
}

// ─── Log ──────────────────────────────────────────────────────────────────────
export interface Log {
  id: string;
  timestamp: string; // ISO date string
  user: string;
  action: string;
  module: string;
  status: "success" | "warning" | "error";
}

export interface LogsResponse {
  logs: Log[];
  total: number;
}

// ─── Access (Role Administration) ────────────────────────────────────────────
export interface Access {
  id: string;
  fullName: string;
  email: string;
  role: "admin" | "manager" | "viewer";
  active: boolean;
  lastAccess: string; // ISO date string
}

export interface AccessResponse {
  access: Access[];
  total: number;
}

// ─── Settings ─────────────────────────────────────────────────────────────────
export interface SettingsData {
  companyName: string;
  defaultRole: "admin" | "manager" | "viewer";
  sessionTimeoutMinutes: number;
  allowSelfRegistration: boolean;
  emailNotifications: boolean;
  requireTwoFactor: boolean;
}

export interface SettingsResponse {
  settings: SettingsData;
}

// ─── Trio ─────────────────────────────────────────────────────────────────────
export interface Trio {
  id: string;
  name: string;
  memberOne: string;
  memberTwo: string;
  memberThree: string;
  status: "active" | "inactive";
}

export interface TriosResponse {
  trios: Trio[];
  total: number;
}

// ─── Upload ───────────────────────────────────────────────────────────────────
export interface UploadResponse {
  success: boolean;
  message: string;
}
