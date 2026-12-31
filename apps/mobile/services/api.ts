import { Platform } from 'react-native';
import {
  createAccountsApi,
  createAnalyticsApi,
  createApiClient,
  createAuthApi,
  createCategoriesApi,
  createCreditCardsApi,
  createGoalsApi,
  createInvestmentsApi,
  createTransactionsApi,
} from '@financas/shared';
import { getStoredAccessToken } from './session-storage';

function resolveApiBaseUrl(): string {
  if (
    Platform.OS === 'web' &&
    typeof globalThis !== 'undefined' &&
    'location' in globalThis &&
    globalThis.location &&
    globalThis.location.hostname !== 'localhost' &&
    globalThis.location.hostname !== '127.0.0.1'
  ) {
    // In production Web (Vercel), route through same-origin /api/* proxy
    // so HttpOnly cookies are first-party (avoids iOS WebKit third-party cookie blocking).
    return '';
  }
  return process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080';
}

export const apiClient = createApiClient({
  baseUrl: resolveApiBaseUrl(),
  getToken: getStoredAccessToken,
});

export const authApi = createAuthApi(apiClient);
export const accountsApi = createAccountsApi(apiClient);
export const categoriesApi = createCategoriesApi(apiClient);
export const transactionsApi = createTransactionsApi(apiClient);
export const creditCardsApi = createCreditCardsApi(apiClient);
export const analyticsApi = createAnalyticsApi(apiClient);
export const goalsApi = createGoalsApi(apiClient);
export const investmentsApi = createInvestmentsApi(apiClient);

export function warmUpApi(): void {
  void apiClient.get('/api/v1/health').catch(() => {
    // Fire-and-forget warm-up ping; ignore transient startup errors
  });
}
