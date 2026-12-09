import apiClient from '@/lib/axios';
import { BackendResponseObject } from './authService';

export interface CommentApiResponse {
  id: number;
  product_id: number;
  user_id?: number;
  user_name?: string;
  content: string;
  created_at?: string;
  updated_at?: string;
}

export const commentService = {
  getAll: (productId: number | string, userId?: number | string): Promise<BackendResponseObject<CommentApiResponse[]>> =>
    apiClient.get('/comments/public/get-all', {
      params: { product_id: productId, ...(userId ? { user_id: userId } : {}) },
    }),

  create: (productId: number | string, content: string): Promise<BackendResponseObject<CommentApiResponse>> =>
    apiClient.post('/comments/user/create', { product_id: Number(productId), content }),

  update: (
    commentId: number | string,
    productId: number | string,
    content: string
  ): Promise<BackendResponseObject<CommentApiResponse>> =>
    apiClient.put(`/comments/user/update/${commentId}`, { product_id: Number(productId), content }),

  deleteByUser: (commentId: number | string): Promise<BackendResponseObject<null>> =>
    apiClient.delete(`/comments/user/delete/${commentId}`),

  deleteByAdmin: (commentId: number | string): Promise<BackendResponseObject<null>> =>
    apiClient.delete(`/comments/admin/delete/${commentId}`),
};
