"use client";

import { useEffect } from "react";

export interface ToastMessage {
  type: "success" | "error";
  text: string;
}

export default function Toast({
  message,
  onClose,
}: {
  message: ToastMessage | null;
  onClose: () => void;
}) {
  useEffect(() => {
    if (!message) return;
    const timer = window.setTimeout(onClose, 3500);
    return () => window.clearTimeout(timer);
  }, [message, onClose]);

  if (!message) return null;

  const success = message.type === "success";
  return (
    <div
      role="status"
      className={`fixed right-5 top-5 z-[70] flex max-w-sm items-start gap-3 rounded-xl border bg-white px-4 py-3 text-sm shadow-xl ${
        success ? "border-green-200 text-green-800" : "border-red-200 text-red-800"
      }`}
    >
      <span className={`font-bold ${success ? "text-green-600" : "text-red-600"}`}>
        {success ? "✓" : "!"}
      </span>
      <span className="flex-1">{message.text}</span>
      <button type="button" onClick={onClose} aria-label="Cerrar notificación">
        ×
      </button>
    </div>
  );
}
