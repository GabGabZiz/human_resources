import type { Metadata } from "next";
import "./styles/globals.css";

export const metadata: Metadata = {
  title: "UCB — Sistema de Recursos Humanos",
  description: "Human Resources frontend",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
