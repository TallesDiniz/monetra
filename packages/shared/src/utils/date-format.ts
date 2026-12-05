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
