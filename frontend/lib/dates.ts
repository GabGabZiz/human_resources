export class InvalidDateFormatError extends Error {
  constructor(value: string) {
    super(
      `La fecha "${value}" no es válida. Utiliza el formato día/mes/año o año-mes-día.`,
    );
    this.name = "InvalidDateFormatError";
  }
}

function pad(value: number): string {
  return String(value).padStart(2, "0");
}

function validatedIsoDate(
  year: number,
  month: number,
  day: number,
  source: string,
): string {
  if (year < 1000 || month < 1 || month > 12 || day < 1 || day > 31) {
    throw new InvalidDateFormatError(source);
  }

  const date = new Date(Date.UTC(year, month - 1, day));
  if (
    date.getUTCFullYear() !== year ||
    date.getUTCMonth() !== month - 1 ||
    date.getUTCDate() !== day
  ) {
    throw new InvalidDateFormatError(source);
  }

  return `${year}-${pad(month)}-${pad(day)}`;
}

/** Converts dates used by the UI to the ISO LocalDate format expected by Java. */
export function formatDateForApi(value: string | Date): string {
  if (value instanceof Date) {
    if (Number.isNaN(value.getTime())) throw new InvalidDateFormatError("fecha");
    return validatedIsoDate(
      value.getFullYear(),
      value.getMonth() + 1,
      value.getDate(),
      value.toString(),
    );
  }

  const trimmed = value.trim();
  if (!trimmed) return "";

  const iso = /^(\d{4})-(\d{2})-(\d{2})(?:T.*)?$/.exec(trimmed);
  if (iso) {
    return validatedIsoDate(
      Number(iso[1]),
      Number(iso[2]),
      Number(iso[3]),
      trimmed,
    );
  }

  const local = /^(\d{1,2})[/-](\d{1,2})[/-](\d{4})$/.exec(trimmed);
  if (local) {
    return validatedIsoDate(
      Number(local[3]),
      Number(local[2]),
      Number(local[1]),
      trimmed,
    );
  }

  throw new InvalidDateFormatError(trimmed);
}

/** Returns yesterday in ISO format for fields validated with Java's @Past. */
export function getPastDateLimit(reference = new Date()): string {
  const previousDate = new Date(reference);
  previousDate.setDate(previousDate.getDate() - 1);
  return formatDateForApi(previousDate);
}

/** Returns the current local date in the format accepted by an HTML date input. */
export function getPresentDateLimit(reference = new Date()): string {
  return formatDateForApi(reference);
}

/** Formats an API LocalDate without applying a timezone conversion. */
export function formatApiDateForDisplay(
  value: string,
  locale = "es-BO",
): string {
  const isoDate = formatDateForApi(value);
  const [year, month, day] = isoDate.split("-").map(Number);
  return new Intl.DateTimeFormat(locale, {
    year: "numeric",
    month: "short",
    day: "2-digit",
    timeZone: "UTC",
  }).format(new Date(Date.UTC(year, month - 1, day)));
}

/** Formats an API LocalDate as month and year for month-based curriculum fields. */
export function formatApiMonthForDisplay(
  value: string,
  locale = "es-BO",
): string {
  const isoDate = formatDateForApi(value);
  const [year, month] = isoDate.split("-").map(Number);
  return new Intl.DateTimeFormat(locale, {
    year: "numeric",
    month: "short",
    timeZone: "UTC",
  }).format(new Date(Date.UTC(year, month - 1, 1)));
}

/** Formats an API LocalDate using only its year. */
export function formatApiYearForDisplay(value: string): string {
  return formatDateForApi(value).slice(0, 4);
}
