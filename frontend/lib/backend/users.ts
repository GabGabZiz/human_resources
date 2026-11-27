import { Access, User } from "@/types";
export interface BackendUser { id: number; userTypeId: number; userTypeName: string; firstName: string; lastName: string; username: string; email: string; gender?: string | null; failedAttempts: number; status: boolean; createdAt: string; }
export function roleFromBackend(role: string): User["role"] { if (role.toUpperCase() === "ADMIN") return "admin"; if (role.toUpperCase() === "RECRUITER") return "manager"; return "viewer"; }
export function toUser(value: BackendUser): User { return { id: String(value.id), fullName: `${value.firstName} ${value.lastName}`.trim(), email: value.email, role: roleFromBackend(value.userTypeName) }; }
export function toAccess(value: BackendUser): Access { return { id: String(value.id), fullName: `${value.firstName} ${value.lastName}`.trim(), email: value.email, role: roleFromBackend(value.userTypeName), active: value.status, lastAccess: value.createdAt }; }
