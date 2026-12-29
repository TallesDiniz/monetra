import type { OpenInvoiceSummaryResponse } from './card';
import type { TransactionResponse, TransactionType } from './transaction';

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

export interface BalanceBucketResponse {
  label: string;
  incomeCents: number;
  expenseCents: number;
}

export interface BalanceAnalyticsResponse {
  period: AnalyticsPeriod;
  year: number;
  month: number | null;
  totalIncomeCents: number;
  totalExpenseCents: number;
  netBalanceCents: number;
  buckets: BalanceBucketResponse[];
}

export interface GetCategoryAnalyticsParams {
  period: AnalyticsPeriod;
  year: number;
  month?: number;
  type?: TransactionType;
}

export interface CategoryBreakdownItemResponse {
  categoryId: number;
  categoryName: string;
  amountCents: number;
  percentage: number;
  previousAmountCents: number;
  deltaAmountCents: number;
  deltaPercentage: number | null;
}

export interface CategoryAnalyticsResponse {
  period: AnalyticsPeriod;
  year: number;
  month: number | null;
  type: TransactionType;
  totalAmountCents: number;
  previousTotalAmountCents: number;
  deltaAmountCents: number;
  deltaPercentage: number | null;
  categories: CategoryBreakdownItemResponse[];
  categoryChanges: CategoryBreakdownItemResponse[];
}
