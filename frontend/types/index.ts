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

// ─── Upload ───────────────────────────────────────────────────────────────────
export interface UploadResponse {
  success: boolean;
  message: string;
}
