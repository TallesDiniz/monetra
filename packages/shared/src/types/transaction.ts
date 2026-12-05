export type TransactionType = 'INCOME' | 'EXPENSE';

export interface TransactionResponse {
  id: number;
  type: TransactionType;
  accountId: number;
  accountName: string;
  categoryId: number;
  categoryName: string;
  description: string;
  amountCents: number;
  date: string;
  createdAt: string;
}

export interface CreateTransactionRequest {
  type: TransactionType;
  accountId: number;
  categoryId: number;
  description: string;
  amountCents: number;
  date: string;
}

export interface UpdateTransactionRequest {
  type: TransactionType;
  accountId: number;
  categoryId: number;
  description: string;
  amountCents: number;
  date: string;
}

export interface ListTransactionsParams {
  year?: number;
  month?: number;
  type?: TransactionType;
  accountId?: number;
  categoryId?: number;
}
