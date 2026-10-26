import { AuthResponse, LoginPayload, SignUpPayload, User } from "@/types";

// Seeded fake users — think of these as pre-loaded test accounts
const MOCK_USERS: User[] = [
  {
    id: "user-001",
    fullName: "Andrew Smith",
    email: "andrew@ucb.edu.bo",
    role: "manager",
    avatarUrl: "https://i.pravatar.cc/40?img=12",
  },
  {
    id: "user-admin-001",
    fullName: "Gabriela Zulema Britta Zizold",
    email: "gabriela.zizold@ucb.edu.bo",
    role: "admin",
    avatarUrl: "https://i.pravatar.cc/40?img=47",
  },
];

export function mockSignUp(payload: SignUpPayload): AuthResponse {
  const newUser: User = {
    id: `user-${Date.now()}`,
    fullName: payload.fullName,
    email: payload.email,
    role: "viewer",
  };
  MOCK_USERS.push(newUser);
  return { user: newUser, token: `mock-token-${newUser.id}` };
}

export function mockLogin(payload: LoginPayload): AuthResponse {
  // In the mock world, any password works — just match by email or fall back to default
  const found = MOCK_USERS.find((u) => u.email === payload.email);
  const user = found ?? MOCK_USERS[0];
  return { user, token: `mock-token-${user.id}` };
}
