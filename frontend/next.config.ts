import type { NextConfig } from "next";
import { dirname } from "path";
import { fileURLToPath } from "url";

const configDir = dirname(fileURLToPath(import.meta.url));

const nextConfig: NextConfig = {
  // Keep tracing/root resolution scoped to the frontend app.
  outputFileTracingRoot: configDir,
};

export default nextConfig;
