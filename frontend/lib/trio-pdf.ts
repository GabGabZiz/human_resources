export async function downloadTrioPdf(trioId: string): Promise<void> {
  const response = await fetch(`/api/trios/${encodeURIComponent(trioId)}/pdf`, {
    cache: "no-store",
  });
  if (!response.ok) {
    const data = await response.json().catch(() => null) as { message?: string } | null;
    throw new Error(data?.message ?? "No fue posible descargar el PDF de la terna.");
  }
  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = `terna-${trioId}.pdf`;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  URL.revokeObjectURL(url);
}
