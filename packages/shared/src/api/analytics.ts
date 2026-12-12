import type { ApiClient } from './auth';
import type {
  BalanceAnalyticsResponse,
  CategoryAnalyticsResponse,
  GetCategoryAnalyticsParams,
  GetHomeSummaryParams,
  HomeSummaryResponse,
} from '../types/analytics';

function buildPeriodQuery(params: GetHomeSummaryParams): URLSearchParams {
  const search = new URLSearchParams();
  search.set('period', params.period);
  search.set('year', String(params.year));
  if (params.period === 'MONTH' && params.month !== undefined) {
    search.set('month', String(params.month));
  }
  return search;
}

export function createAnalyticsApi(client: ApiClient) {
  return {
    getSummary: (params: GetHomeSummaryParams) => {
      const search = buildPeriodQuery(params);
      return client.get<HomeSummaryResponse>(
        `/api/v1/analytics/summary?${search.toString()}`
      );
    },
    getBalance: (params: GetHomeSummaryParams) => {
      const search = buildPeriodQuery(params);
      return client.get<BalanceAnalyticsResponse>(
        `/api/v1/analytics/balance?${search.toString()}`
      );
    },
    getByCategory: (params: GetCategoryAnalyticsParams) => {
      const search = buildPeriodQuery(params);
      if (params.type) {
        search.set('type', params.type);
      }
      return client.get<CategoryAnalyticsResponse>(
        `/api/v1/analytics/by-category?${search.toString()}`
      );
    },
  };
}
