import type { ApiClient } from './auth';
import type {
  CategoryResponse,
  CategoryType,
  CreateCategoryRequest,
  UpdateCategoryRequest,
} from '../types/category';

export interface ListCategoriesParams {
  type?: CategoryType;
  includeArchived?: boolean;
}

export function createCategoriesApi(client: ApiClient) {
  return {
    list: (params: ListCategoriesParams = {}) => {
      const searchParams = new URLSearchParams();
      if (params.type) {
        searchParams.set('type', params.type);
      }
      if (params.includeArchived !== undefined) {
        searchParams.set('includeArchived', params.includeArchived ? 'true' : 'false');
      }
      const query = searchParams.toString();
      return client.get<CategoryResponse[]>(
        query ? `/api/v1/categories?${query}` : '/api/v1/categories'
      );
    },
    create: (payload: CreateCategoryRequest) =>
      client.post<CategoryResponse>('/api/v1/categories', payload),
    rename: (categoryId: number, payload: UpdateCategoryRequest) =>
      client.patch<CategoryResponse>(`/api/v1/categories/${categoryId}`, payload),
    archive: (categoryId: number) =>
      client.post<CategoryResponse>(`/api/v1/categories/${categoryId}/archive`),
    delete: (categoryId: number) =>
      client.delete<void>(`/api/v1/categories/${categoryId}`),
  };
}
