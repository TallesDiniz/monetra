/**
 * Formats an integer amount in cents as Brazilian Real (pt-BR).
 * Examples:
 *  - 123456  -> "R$ 1.234,56"
 *  - -123456 -> "-R$ 1.234,56"
 *  - 0       -> "R$ 0,00"
 */
export function formatCurrency(cents: number): string {
  if (!Number.isFinite(cents)) {
    throw new Error('Valor em centavos inválido.');
  }

  const normalizedCents = Math.trunc(cents);
  const isNegative = normalizedCents < 0;
  const absoluteCents = Math.abs(normalizedCents);

  const integerPart = Math.floor(absoluteCents / 100);
  const fractionalPart = String(absoluteCents % 100).padStart(2, '0');
  const formattedInteger = integerPart
    .toString()
    .replace(/\B(?=(\d{3})+(?!\d))/g, '.');

  const prefix = isNegative ? '-R$ ' : 'R$ ';
  return `${prefix}${formattedInteger},${fractionalPart}`;
}

/**
 * Parses a BRL currency string (e.g. "R$ 1.234,56", "1234,56", "-50,00")
 * into exact integer cents without floating-point rounding issues.
 */
export function parseCurrencyToCents(input: string): number {
  const trimmed = input.trim();
  if (!trimmed) {
    return 0;
  }

  const isNegative = trimmed.startsWith('-');
  const cleaned = trimmed.replace(/[R$\s-]/g, '');
  if (!cleaned) {
    return 0;
  }

  const hasComma = cleaned.includes(',');
  let integerDigits: string;
  let decimalDigits: string;

  if (hasComma) {
    const [intPart, decPart = ''] = cleaned.split(',');
    integerDigits = intPart.replace(/\D/g, '') || '0';
    decimalDigits = decPart.replace(/\D/g, '').slice(0, 2).padEnd(2, '0');
  } else {
    integerDigits = cleaned.replace(/\D/g, '') || '0';
    decimalDigits = '00';
  }

  const totalCents = Number(integerDigits) * 100 + Number(decimalDigits);
  if (totalCents === 0) {
    return 0;
  }

  return isNegative ? -totalCents : totalCents;
}
