export type InvoiceStatus = 'OPEN' | 'PARTIAL' | 'PAID' | 'OVERDUE';

export type CreditCardBankCode =
  | 'NUBANK'
  | 'INTER'
  | 'ITAU'
  | 'BRADESCO'
  | 'SANTANDER'
  | 'BB'
  | 'CAIXA'
  | 'C6'
  | 'MERCADO_PAGO'
  | 'BTG'
  | 'XP'
  | 'PICPAY'
  | 'OTHER';

export interface CreditCardBankOption {
  code: CreditCardBankCode;
  label: string;
  shortLabel: string;
}

export const CREDIT_CARD_BANKS: CreditCardBankOption[] = [
  { code: 'NUBANK', label: 'Nubank', shortLabel: 'Nu' },
  { code: 'INTER', label: 'Inter', shortLabel: 'in' },
  { code: 'ITAU', label: 'Itaú', shortLabel: 'It' },
  { code: 'BRADESCO', label: 'Bradesco', shortLabel: 'Br' },
  { code: 'SANTANDER', label: 'Santander', shortLabel: 'Sa' },
  { code: 'BB', label: 'Banco do Brasil', shortLabel: 'BB' },
  { code: 'CAIXA', label: 'Caixa', shortLabel: 'Cx' },
  { code: 'C6', label: 'C6 Bank', shortLabel: 'C6' },
  { code: 'MERCADO_PAGO', label: 'Mercado Pago', shortLabel: 'MP' },
  { code: 'BTG', label: 'BTG Pactual', shortLabel: 'BTG' },
  { code: 'XP', label: 'XP', shortLabel: 'XP' },
  { code: 'PICPAY', label: 'PicPay', shortLabel: 'PP' },
  { code: 'OTHER', label: 'Outro', shortLabel: '' },
];

export interface CreditCardResponse {
  id: number;
  name: string;
  bankCode: CreditCardBankCode | string;
  limitCents: number;
  usedLimitCents: number;
  remainingLimitCents: number;
  closingDay: number;
  dueDay: number;
  archived: boolean;
  archivedAt: string | null;
  createdAt: string;
}

export interface CreateCreditCardRequest {
  name: string;
  bankCode?: CreditCardBankCode | string;
  limitCents: number;
  closingDay: number;
  dueDay: number;
}

export interface UpdateCreditCardRequest {
  name: string;
  bankCode?: CreditCardBankCode | string;
  limitCents: number;
  closingDay: number;
  dueDay: number;
}

export interface CreateCardPurchaseRequest {
  categoryId: number;
  description: string;
  totalAmountCents: number;
  installmentCount: number;
  purchaseDate: string;
}

export interface UpdateCardPurchaseRequest {
  categoryId: number;
  description: string;
  totalAmountCents: number;
  installmentCount: number;
  purchaseDate: string;
}

export interface InstallmentSummaryResponse {
  id: number;
  installmentNumber: number;
  invoiceId: number;
  invoiceYearMonth: string;
  amountCents: number;
}

export interface CardPurchaseResponse {
  id: number;
  creditCardId: number;
  categoryId: number;
  categoryName: string;
  description: string;
  totalAmountCents: number;
  installmentCount: number;
  purchaseDate: string;
  limitExceededWarning: boolean;
  warningMessage: string | null;
  installments: InstallmentSummaryResponse[];
  createdAt: string;
}

export interface InvoiceItemResponse {
  installmentId: number;
  purchaseId: number;
  description: string;
  categoryId: number;
  categoryName: string;
  purchaseDate: string;
  installmentNumber: number;
  installmentCount: number;
  amountCents: number;
}

export interface InvoiceDetailResponse {
  invoiceId: number | null;
  creditCardId: number;
  creditCardName: string;
  yearMonth: string;
  closingDate: string;
  dueDate: string;
  totalAmountCents: number;
  paidAmountCents: number;
  remainingAmountCents: number;
  status: InvoiceStatus;
  items: InvoiceItemResponse[];
}

export interface OpenInvoiceSummaryResponse {
  invoiceId: number;
  creditCardId: number;
  creditCardName: string;
  yearMonth: string;
  closingDate: string;
  dueDate: string;
  totalAmountCents: number;
  paidAmountCents: number;
  remainingAmountCents: number;
  status: InvoiceStatus;
}

export interface UpdateInvoiceRequest {
  closingDate: string;
  dueDate: string;
  totalAmountCents: number;
}

export interface CreateInvoicePaymentRequest {
  accountId: number;
  amountCents: number;
  paymentDate: string;
}

export interface UpdateInvoicePaymentRequest {
  accountId: number;
  amountCents: number;
  paymentDate: string;
}

export interface InvoicePaymentAllocationResponse {
  categoryId: number;
  categoryName: string;
  amountCents: number;
}

export interface InvoicePaymentResponse {
  id: number;
  invoiceId: number;
  accountId: number;
  accountName: string;
  amountCents: number;
  paymentDate: string;
  createdAt: string;
  invoiceTotalAmountCents: number;
  invoicePaidAmountCents: number;
  invoiceRemainingAmountCents: number;
  invoiceStatus: InvoiceStatus;
  allocations: InvoicePaymentAllocationResponse[];
}
