import {
  createAccountsApi,
  createAnalyticsApi,
  createApiClient,
  createAuthApi,
  createCategoriesApi,
  createCreditCardsApi,
  createTransactionsApi,
} from '@financas/shared';
import { getStoredAccessToken } from './session-storage';

const API_BASE_URL = process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080';

export const apiClient = createApiClient({
  baseUrl: API_BASE_URL,
  getToken: getStoredAccessToken,
});

export const authApi = createAuthApi(apiClient);
export const accountsApi = createAccountsApi(apiClient);
export const categoriesApi = createCategoriesApi(apiClient);
export const transactionsApi = createTransactionsApi(apiClient);
export const creditCardsApi = createCreditCardsApi(apiClient);
export const analyticsApi = createAnalyticsApi(apiClient);
