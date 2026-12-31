import type { ApiClient } from './auth';
import type {
  CreateInvestmentMovementRequest,
  CreateInvestmentRequest,
  InvestmentMovementResponse,
  InvestmentPortfolioSummaryResponse,
  InvestmentResponse,
  UpdateInvestmentRequest,
} from '../types/investment';

export function createInvestmentsApi(client: ApiClient) {
  return {
    getSummary: () =>
      client.get<InvestmentPortfolioSummaryResponse>('/api/v1/investments/summary'),
    create: (payload: CreateInvestmentRequest) =>
      client.post<InvestmentResponse>('/api/v1/investments', payload),
    update: (investmentId: number, payload: UpdateInvestmentRequest) =>
      client.put<InvestmentResponse>(`/api/v1/investments/${investmentId}`, payload),
    registerMovement: (
      investmentId: number,
      payload: CreateInvestmentMovementRequest
    ) =>
      client.post<InvestmentResponse>(
        `/api/v1/investments/${investmentId}/movements`,
        payload
      ),
    listMovements: (investmentId: number) =>
      client.get<InvestmentMovementResponse[]>(
        `/api/v1/investments/${investmentId}/movements`
      ),
    delete: (investmentId: number) =>
      client.delete<void>(`/api/v1/investments/${investmentId}`),
  };
}
