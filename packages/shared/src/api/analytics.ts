import type { ApiClient } from './auth';
import type {
  GetHomeSummaryParams,
  HomeSummaryResponse,
} from '../types/analytics';

export function createAnalyticsApi(client: ApiClient) {
  return {
    getSummary: (params: GetHomeSummaryParams) => {
      const search = new URLSearchParams();
      search.set('period', params.period);
      search.set('year', String(params.year));
      if (params.period === 'MONTH' && params.month !== undefined) {
        search.set('month', String(params.month));
      }
      return client.get<HomeSummaryResponse>(
        `/api/v1/analytics/summary?${search.toString()}`
      );
    },
  };
}
