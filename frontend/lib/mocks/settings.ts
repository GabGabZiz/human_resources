import { SettingsData, SettingsResponse } from "@/types";

// Seeded settings — mirrors a basic role administration configuration
const MOCK_SETTINGS: SettingsData = {
  companyName: "Universidad Catolica Boliviana",
  defaultRole: "viewer",
  sessionTimeoutMinutes: 30,
  allowSelfRegistration: false,
  emailNotifications: true,
  requireTwoFactor: false,
};

export function mockGetSettings(): SettingsResponse {
  return {
    settings: MOCK_SETTINGS,
  };
}

export function mockSaveSettings(settings: SettingsData): SettingsResponse {
  // Simulate persistence by returning the payload
  return {
    settings,
  };
}
