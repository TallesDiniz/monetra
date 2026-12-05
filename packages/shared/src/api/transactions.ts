import type { ApiClient } from './auth';
import type {
  CreateTransactionRequest,
  ListTransactionsParams,
  TransactionResponse,
  UpdateTransactionRequest,
} from '../types/transaction';

export function createTransactionsApi(client: ApiClient) {
  return {
    list: (params: ListTransactionsParams = {}) => {
      const searchParams = new URLSearchParams();
      if (params.year !== undefined) {
        searchParams.set('year', String(params.year));
      }
      if (params.month !== undefined) {
        searchParams.set('month', String(params.month));
      }
      if (params.type) {
        searchParams.set('type', params.type);
      }
      if (params.accountId !== undefined) {
        searchParams.set('accountId', String(params.accountId));
      }
      if (params.categoryId !== undefined) {
        searchParams.set('categoryId', String(params.categoryId));
      }
      const query = searchParams.toString();
      return client.get<TransactionResponse[]>(
        query ? `/api/v1/transactions?${query}` : '/api/v1/transactions'
      );
    },
    findById: (transactionId: number) =>
      client.get<TransactionResponse>(`/api/v1/transactions/${transactionId}`),
    create: (payload: CreateTransactionRequest) =>
      client.post<TransactionResponse>('/api/v1/transactions', payload),
    update: (transactionId: number, payload: UpdateTransactionRequest) =>
      client.put<TransactionResponse>(`/api/v1/transactions/${transactionId}`, payload),
    delete: (transactionId: number) =>
      client.delete<void>(`/api/v1/transactions/${transactionId}`),
  };
}
