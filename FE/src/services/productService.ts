import apiClient from '@/lib/axios';
import { BackendPageResponse } from './authService';

export interface ProductSizeApi {
  id?: number;
  size_id?: number;
  size_name?: string;
  name?: string;
  color?: string;
  total?: number;
  quantity?: number;
  stock?: number;
}

export interface ProductApiResponse {
  id: number;
  name: string;
  thumbnail: string;
  description?: string;
  weight?: number;
  cost?: number;
  display_price?: number;
  price: number;
  discount_badge?: string;
  special_offer?: boolean;
  in_stock?: boolean;
  images?: string[];
  category_name?: string;
  category_id?: number;
  sizes?: ProductSizeApi[];
  total_stock?: number;
  active?: boolean;
  discount_amount?: number;
  is_percent?: boolean;
  product_type?: 'SHOES' | 'CLOTHING';
  gender?: 'MALE' | 'FEMALE' | 'UNISEX' | 'KIDS';
  color?: string;
  material?: string;
  brand?: string;
  sub_category?: string;
  created_at?: string;
}

export interface SearchProductsParams {
  keyword?: string;
  categoryId?: number;
  minPrice?: number;
  maxPrice?: number;
  active?: boolean;
  page?: number;
  limit?: number;
  sortBy?: string;
}

export const productService = {
  search: (params?: SearchProductsParams): Promise<BackendPageResponse<ProductApiResponse>> =>
    apiClient.get('/products/public/search', { params }),

  getById: (id: number | string): Promise<ProductApiResponse> =>
    apiClient.get(`/products/public/${id}`),

  getTopThumbnails: (): Promise<unknown[]> =>
    apiClient.get('/products/public/thumbnails'),

  create: (formData: FormData): Promise<ProductApiResponse> =>
    apiClient.post('/products/admin/create', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),

  update: (id: number | string, formData: FormData): Promise<ProductApiResponse> =>
    apiClient.put(`/products/admin/update/${id}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),

  delete: (id: number | string): Promise<string> =>
    apiClient.delete(`/products/admin/delete/${id}`),

  importExcel: (file: File): Promise<unknown> => {
    const formData = new FormData();
    formData.append('file', file);
    return apiClient.post('/products/admin/uploads/excel', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};
