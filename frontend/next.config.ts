import type { NextConfig } from "next";
import { dirname } from "path";
import { fileURLToPath } from "url";

const configDir = dirname(fileURLToPath(import.meta.url));

const nextConfig: NextConfig = {
  // Keep tracing/root resolution scoped to the frontend app.
  outputFileTracingRoot: configDir,
  distDir: process.env.CODEX_TEST_DIST_DIR ?? ".next",
  async redirects() {
    return [
      {
        source: "/home/dashboard/summary",
        destination: "/home/dashboard/overview",
        permanent: false,
      },
      {
        source: "/home/access",
        destination: "/home/access-management",
        permanent: false,
      },
      {
        source: "/home/logs",
        destination: "/home/audit",
        permanent: false,
      },
    ];
  },
};

export default nextConfig;
