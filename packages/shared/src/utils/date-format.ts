const SHORT_MONTHS_PT_BR = [
  'jan',
  'fev',
  'mar',
  'abr',
  'mai',
  'jun',
  'jul',
  'ago',
  'set',
  'out',
  'nov',
  'dez',
];

const FULL_MONTHS_PT_BR = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
];

export function formatShortPtBrDate(isoDate: string): string {
  const parts = isoDate.split('-');
  if (parts.length !== 3) {
    return isoDate;
  }
  const year = Number(parts[0]);
  const month = Number(parts[1]);
  const day = Number(parts[2]);
  if (month < 1 || month > 12 || !Number.isInteger(day) || !Number.isInteger(year)) {
    return isoDate;
  }
  return `${String(day).padStart(2, '0')} ${SHORT_MONTHS_PT_BR[month - 1]} ${year}`;
}

export function formatMonthYearPtBr(year: number, month: number): string {
  if (month < 1 || month > 12) {
    return `${month}/${year}`;
  }
  return `${FULL_MONTHS_PT_BR[month - 1]} ${year}`;
}

/** Converts ISO date "YYYY-MM-DD" to Brazilian format "DD-MM-AAAA". */
export function isoToBrDate(isoDate: string): string {
  const parts = isoDate.trim().split('-');
  if (parts.length !== 3 || parts[0].length !== 4) {
    return isoDate;
  }
  return `${parts[2]}-${parts[1]}-${parts[0]}`;
}

/** Auto-formats user input digits as "DD-MM-AAAA". */
export function maskBrDateInput(raw: string): string {
  const digits = raw.replace(/\D/g, '').slice(0, 8);
  if (digits.length <= 2) {
    return digits;
  }
  if (digits.length <= 4) {
    return `${digits.slice(0, 2)}-${digits.slice(2)}`;
  }
  return `${digits.slice(0, 2)}-${digits.slice(2, 4)}-${digits.slice(4)}`;
}

/** Converts "DD-MM-AAAA" (or "DD/MM/AAAA") to ISO "YYYY-MM-DD", or null if invalid. */
export function brDateToIso(brDate: string): string | null {
  const match = /^(\d{2})[-/](\d{2})[-/](\d{4})$/.exec(brDate.trim());
  if (!match) {
    return null;
  }
  const day = Number(match[1]);
  const month = Number(match[2]);
  const year = Number(match[3]);
  if (month < 1 || month > 12 || day < 1 || day > 31) {
    return null;
  }
  const parsed = new Date(Date.UTC(year, month - 1, day));
  if (
    parsed.getUTCFullYear() !== year ||
    parsed.getUTCMonth() !== month - 1 ||
    parsed.getUTCDate() !== day
  ) {
    return null;
  }
  return `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}
