import type { InvoiceStatus } from '../types/card';
import { isValidIsoDate } from './transaction-validation';

export interface CreditCardFormInput {
  name: string;
  limitCents: number;
  closingDay: number;
  dueDay: number;
}

export interface CreditCardFormErrors {
  name?: string;
  limitCents?: string;
  closingDay?: string;
  dueDay?: string;
}

export function validateCreditCardForm(
  input: CreditCardFormInput
): CreditCardFormErrors {
  const errors: CreditCardFormErrors = {};
  const trimmedName = input.name.trim();

  if (!trimmedName) {
    errors.name = 'O nome do cartão é obrigatório.';
  } else if (trimmedName.length > 100) {
    errors.name = 'O nome do cartão deve ter no máximo 100 caracteres.';
  }

  if (!Number.isInteger(input.limitCents) || input.limitCents <= 0) {
    errors.limitCents = 'Informe um limite maior que zero.';
  }

  if (!Number.isInteger(input.closingDay) || input.closingDay < 1 || input.closingDay > 31) {
    errors.closingDay = 'O dia de fechamento deve estar entre 1 e 31.';
  }

  if (!Number.isInteger(input.dueDay) || input.dueDay < 1 || input.dueDay > 31) {
    errors.dueDay = 'O dia de vencimento deve estar entre 1 e 31.';
  }

  return errors;
}

export function formatInvoiceStatusPtBr(status: InvoiceStatus): string {
  switch (status) {
    case 'PAID':
      return 'Paga';
    case 'PARTIAL':
      return 'Parcial';
    case 'OVERDUE':
      return 'Vencida';
    case 'OPEN':
    default:
      return 'Aberta';
  }
}

export function toYearMonth(year: number, month: number): string {
  return `${year}-${String(month).padStart(2, '0')}`;
}

export interface InvoicePaymentFormInput {
  accountId: number | null;
  amountCents: number;
  remainingAmountCents: number;
  paymentDate: string;
}

export interface InvoicePaymentFormErrors {
  accountId?: string;
  amountCents?: string;
  paymentDate?: string;
}

export function validateInvoicePaymentForm(
  input: InvoicePaymentFormInput
): InvoicePaymentFormErrors {
  const errors: InvoicePaymentFormErrors = {};

  if (input.accountId === null || !Number.isInteger(input.accountId)) {
    errors.accountId = 'Selecione a conta de pagamento.';
  }

  if (!Number.isInteger(input.amountCents) || input.amountCents <= 0) {
    errors.amountCents = 'Informe um valor maior que zero.';
  } else if (
    Number.isInteger(input.remainingAmountCents) &&
    input.remainingAmountCents > 0 &&
    input.amountCents > input.remainingAmountCents
  ) {
    errors.amountCents = 'O valor não pode exceder o saldo restante da fatura.';
  }

  if (!isValidIsoDate(input.paymentDate)) {
    errors.paymentDate = 'Informe uma data válida no formato AAAA-MM-DD.';
  }

  return errors;
}
