const ISO_DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;

export interface TransactionFormInput {
  amountCents: number;
  description: string;
  date: string;
  accountId: number | null;
  categoryId: number | null;
}

export interface TransactionFormErrors {
  amountCents?: string;
  description?: string;
  date?: string;
  accountId?: string;
  categoryId?: string;
}

export function extractDigitsToCents(text: string): number {
  const digits = text.replace(/\D/g, '');
  if (!digits) {
    return 0;
  }
  const parsed = Number.parseInt(digits, 10);
  return Number.isSafeInteger(parsed) ? parsed : 0;
}

export function isValidIsoDate(value: string): boolean {
  if (!ISO_DATE_REGEX.test(value)) {
    return false;
  }
  const [yearStr, monthStr, dayStr] = value.split('-');
  const year = Number(yearStr);
  const month = Number(monthStr);
  const day = Number(dayStr);

  const date = new Date(Date.UTC(year, month - 1, day));
  return (
    date.getUTCFullYear() === year &&
    date.getUTCMonth() === month - 1 &&
    date.getUTCDate() === day
  );
}

export function getTodayIsoDate(now: Date = new Date()): string {
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function validateTransactionForm(
  input: TransactionFormInput
): TransactionFormErrors {
  const errors: TransactionFormErrors = {};

  if (!Number.isInteger(input.amountCents) || input.amountCents <= 0) {
    errors.amountCents = 'Informe um valor maior que zero.';
  }

  const trimmedDescription = input.description.trim();
  if (!trimmedDescription) {
    errors.description = 'A descrição é obrigatória.';
  } else if (trimmedDescription.length > 255) {
    errors.description = 'A descrição deve ter no máximo 255 caracteres.';
  }

  if (!input.date.trim()) {
    errors.date = 'A data é obrigatória.';
  } else if (!isValidIsoDate(input.date.trim())) {
    errors.date = 'Informe uma data válida no formato AAAA-MM-DD.';
  }

  if (input.accountId === null) {
    errors.accountId = 'Selecione uma conta.';
  }

  if (input.categoryId === null) {
    errors.categoryId = 'Selecione uma categoria.';
  }

  return errors;
}
