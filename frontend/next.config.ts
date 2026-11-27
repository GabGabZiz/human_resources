import type { NextConfig } from "next";
import { dirname } from "path";
import { fileURLToPath } from "url";

const configDir = dirname(fileURLToPath(import.meta.url));

const nextConfig: NextConfig = {
  // Keep tracing/root resolution scoped to the frontend app.
  outputFileTracingRoot: configDir,
  distDir: process.env.CODEX_TEST_DIST_DIR ?? ".next",
  experimental: {
    // Support-document uploads pass through proxy.ts for authorization. Keep
    // this aligned with Spring's multipart max-request-size (64 MB), otherwise
    // Next truncates the request at its 10 MB default before it reaches the API.
    proxyClientMaxBodySize: "64mb",
  },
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
