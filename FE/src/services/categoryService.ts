import apiClient from '@/lib/axios';
import { BackendResponseObject } from './authService';

export interface CategoryApiResponse {
  id: number;
  name: string;
  active: boolean;
  created_at?: string;
  updated_at?: string;
}

export interface CategoryPayload {
  name: string;
  active?: boolean;
}

export const categoryService = {
  getAll: (): Promise<BackendResponseObject<CategoryApiResponse[]>> =>
    apiClient.get('/categories/public/get-all'),

  search: (params?: {
    page?: number;
    limit?: number;
    keyword?: string;
    active?: string;
  }): Promise<BackendResponseObject<{ content: CategoryApiResponse[] }>> =>
    apiClient.get('/categories/public/search', { params }),

  getById: (id: number | string): Promise<BackendResponseObject<CategoryApiResponse>> =>
    apiClient.get(`/categories/public/get/${id}`),

  create: (payload: CategoryPayload): Promise<BackendResponseObject<CategoryApiResponse>> =>
    apiClient.post('/categories/admin/create', payload),

  update: (
    id: number | string,
    payload: CategoryPayload
  ): Promise<BackendResponseObject<CategoryApiResponse>> =>
    apiClient.patch(`/categories/admin/update/${id}`, payload),

  delete: (id: number | string): Promise<BackendResponseObject<null>> =>
    apiClient.delete(`/categories/admin/delete/${id}`),
};
