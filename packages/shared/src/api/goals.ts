import type { ApiClient } from './auth';
import type {
  ContributeGoalRequest,
  CreateGoalItemRequest,
  CreateGoalRequest,
  GoalResponse,
  UpdateGoalItemRequest,
  UpdateGoalRequest,
} from '../types/goal';

export function createGoalsApi(client: ApiClient) {
  return {
    list: (includeArchived = false) =>
      client.get<GoalResponse[]>(
        `/api/v1/goals?includeArchived=${includeArchived ? 'true' : 'false'}`
      ),
    create: (payload: CreateGoalRequest) =>
      client.post<GoalResponse>('/api/v1/goals', payload),
    update: (goalId: number, payload: UpdateGoalRequest) =>
      client.put<GoalResponse>(`/api/v1/goals/${goalId}`, payload),
    contribute: (goalId: number, payload: ContributeGoalRequest) =>
      client.post<GoalResponse>(`/api/v1/goals/${goalId}/contribute`, payload),
    archive: (goalId: number) =>
      client.post<GoalResponse>(`/api/v1/goals/${goalId}/archive`),
    delete: (goalId: number) => client.delete<void>(`/api/v1/goals/${goalId}`),
    addItem: (goalId: number, payload: CreateGoalItemRequest) =>
      client.post<GoalResponse>(`/api/v1/goals/${goalId}/items`, payload),
    updateItem: (goalId: number, itemId: number, payload: UpdateGoalItemRequest) =>
      client.put<GoalResponse>(
        `/api/v1/goals/${goalId}/items/${itemId}`,
        payload
      ),
    deleteItem: (goalId: number, itemId: number) =>
      client.delete<GoalResponse>(`/api/v1/goals/${goalId}/items/${itemId}`),
  };
}
