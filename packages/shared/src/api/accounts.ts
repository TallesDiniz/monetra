import type { ApiClient } from './auth';
import type {
  AccountResponse,
  CreateAccountRequest,
  UpdateAccountRequest,
} from '../types/account';

export function createAccountsApi(client: ApiClient) {
  return {
    list: (includeArchived = false) =>
      client.get<AccountResponse[]>(
        `/api/v1/accounts?includeArchived=${includeArchived ? 'true' : 'false'}`
      ),
    findById: (accountId: number) =>
      client.get<AccountResponse>(`/api/v1/accounts/${accountId}`),
    create: (payload: CreateAccountRequest) =>
      client.post<AccountResponse>('/api/v1/accounts', payload),
    rename: (accountId: number, payload: UpdateAccountRequest) =>
      client.patch<AccountResponse>(`/api/v1/accounts/${accountId}`, payload),
    archive: (accountId: number) =>
      client.post<AccountResponse>(`/api/v1/accounts/${accountId}/archive`),
    unarchive: (accountId: number) =>
      client.post<AccountResponse>(`/api/v1/accounts/${accountId}/unarchive`),
    delete: (accountId: number) =>
      client.delete<void>(`/api/v1/accounts/${accountId}`),
  };
}
