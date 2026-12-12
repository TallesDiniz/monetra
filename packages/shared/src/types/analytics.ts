import type { OpenInvoiceSummaryResponse } from './card';
import type { TransactionResponse } from './transaction';

export type AnalyticsPeriod = 'MONTH' | 'YEAR';

export interface GetHomeSummaryParams {
  period: AnalyticsPeriod;
  year: number;
  month?: number;
}

export interface HomeSummaryResponse {
  period: AnalyticsPeriod;
  year: number;
  month: number | null;
  totalBalanceCents: number;
  periodIncomeCents: number;
  periodExpenseCents: number;
  expenseRatioPercent: number;
  totalOpenInvoicesCents: number;
  openInvoices: OpenInvoiceSummaryResponse[];
  recentTransactions: TransactionResponse[];
}
