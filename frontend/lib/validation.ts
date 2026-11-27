export type FieldErrors<T extends string = string> = Partial<Record<T, string>>;

export function hasFieldErrors<T extends string>(errors: FieldErrors<T>): boolean {
  return Object.values(errors).some((message) => Boolean(message));
}

export function focusFirstInvalidField<T extends string>(errors: FieldErrors<T>): void {
  const firstField = Object.keys(errors).find((field) => Boolean(errors[field as T]));
  if (!firstField) return;

  window.requestAnimationFrame(() => {
    const element = document.querySelector<HTMLElement>(`[name="${CSS.escape(firstField)}"]`);
    element?.focus();
    element?.scrollIntoView({ behavior: "smooth", block: "center" });
  });
}

export function isValidEmail(value: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim());
}

export function isValidPhone(value: string): boolean {
  return /^[+()\d][+()\d\s-]{5,29}$/.test(value.trim());
}

export function isValidDocumentNumber(value: string): boolean {
  return /^[\p{L}\d][\p{L}\d .\/-]{2,49}$/u.test(value.trim());
}

export function trimmedOrEmpty(value: string): string {
  return value.trim();
}
