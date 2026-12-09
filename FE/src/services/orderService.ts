import apiClient from '@/lib/axios';
import { BackendPageResponse, BackendResponseObject } from './authService';

export interface OrderCartItemPayload {
  product_id: number;
  quantity: number;
  weight?: number;
  size_id?: number;
}

export interface CreateOrderPayload {
  user_id?: number;
  fullname: string;
  email: string;
  phone_number: string;
  address: string;
  note?: string;
  total_money: number;
  payment_method_id?: number;
  coupon_code?: string;
  coupon_codes?: string[];
  items: OrderCartItemPayload[];
}

export interface OrderDetailApi {
  id: number;
  product_id?: number;
  product_name?: string;
  product_thumbnail?: string;
  price: number;
  number_of_products: number;
  total_money: number;
  size?: string;
  color?: string;
}

export interface OrderApiResponse {
  id: number;
  user_id: number;
  fullname: string;
  phone_number: string;
  email: string;
  address: string;
  note?: string;
  order_date: string;
  status: string;
  total_money: number;
  shipping_address?: string;
  shipping_date?: string;
  payment_method?: string;
  coupon_code?: string;
  coupon_discount?: number;
  order_details?: OrderDetailApi[];
  tracking_number?: string;
  cancellation_reason?: string;
  payment_status?: 'PAID' | 'UNPAID' | 'REFUNDED';
  paid_at?: string;
  has_successful_transaction?: boolean;
  payment_gateway?: string;
  transaction_id?: string;
}

export interface MonthlyRevenueApi {
  month: number;
  profit: number;
}

export const orderService = {
  create: (payload: CreateOrderPayload): Promise<BackendResponseObject<OrderApiResponse>> =>
    apiClient.post('/orders/user/create', payload),

  getByUser: (
    userId: number | string,
    params?: { keyword?: string; status?: string; page?: number; limit?: number }
  ): Promise<BackendPageResponse<OrderApiResponse>> =>
    apiClient.get(`/orders/user/${userId}`, { params }),

  getDetail: (orderId: number | string): Promise<BackendResponseObject<OrderApiResponse>> =>
    apiClient.get(`/orders/user/detail/${orderId}`),

  cancelOrder: (orderId: number | string, reason?: string): Promise<BackendResponseObject<null>> =>
    apiClient.put(`/orders/user/cancel/${orderId}`, null, { params: { reason } }),

  updateUserOrder: (
    orderId: number | string,
    payload: CreateOrderPayload
  ): Promise<BackendResponseObject<OrderApiResponse>> =>
    apiClient.patch(`/orders/user/update/${orderId}`, payload),

  // Admin endpoints
  getAllAdmin: (params?: {
    keyword?: string;
    status?: string;
    page?: number;
    limit?: number;
  }): Promise<BackendPageResponse<OrderApiResponse>> =>
    apiClient.get('/orders/admin/get-all-orders', { params }),

  updateAdminOrder: (
    orderId: number | string,
    payload: CreateOrderPayload
  ): Promise<BackendResponseObject<OrderApiResponse>> =>
    apiClient.patch(`/orders/admin/update/${orderId}`, payload),

  updateStatus: (
    orderId: number | string,
    status: string,
    reason?: string
  ): Promise<BackendResponseObject<OrderApiResponse>> =>
    apiClient.patch(`/orders/admin/order/${orderId}/status`, { status, reason }),

  updatePaymentStatus: (
    orderId: number | string,
    paymentStatus: string
  ): Promise<BackendResponseObject<OrderApiResponse>> =>
    apiClient.patch(`/orders/admin/order/${orderId}/payment-status`, { paymentStatus }),

  getRfmAnalytics: (): Promise<BackendResponseObject<unknown[]>> =>
    apiClient.get('/orders/admin/analytics/rfm'),

  getRetentionAnalytics: (): Promise<BackendResponseObject<unknown[]>> =>
    apiClient.get('/orders/admin/analytics/retention'),

  getProductRevenueStats: (params?: {
    start?: string;
    end?: string;
    page?: number;
    limit?: number;
    categoryId?: number;
  }): Promise<unknown> =>
    apiClient.get('/orders/admin/revenue/products', { params }),

  exportProductRevenueExcel: (params?: {
    start?: string;
    end?: string;
    categoryId?: number;
  }): Promise<Blob> =>
    apiClient.get('/orders/admin/revenue/products/export', {
      params,
      responseType: 'blob',
    }),

  getRevenueChart: (params?: {
    start?: string;
    end?: string;
    categoryId?: number;
  }): Promise<MonthlyRevenueApi[]> =>
    apiClient.get('/orders/admin/revenue/chart', { params }),
};
