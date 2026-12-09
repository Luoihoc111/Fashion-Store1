import apiClient from '@/lib/axios';
import { BackendPageResponse, BackendResponseObject } from './authService';
import { CreateOrderPayload, OrderCartItemPayload } from './orderService';

export interface CouponApiResponse {
  id: number;
  code: string;
  name: string;
  active: boolean;
  discount_amount: number;
  is_percent: boolean;
  attribute?: string;
  operator?: string;
  value?: string;
  apply_to_all: boolean;
  product_id?: number | null;
  product_name?: string | null;
  assigned_user_id?: number | null;
  assigned_user_name?: string | null;
  assigned_user_phone?: string | null;
  min_order_value?: number;
  max_discount_amount?: number | null;
  starts_at?: string | null;
  expires_at?: string | null;
  usage_limit?: number | null;
  used_count?: number;
  used?: boolean | null;
  used_at?: string | null;
  expired?: boolean;
  created_at?: string;
  updated_at?: string;
}

export interface CouponPayload {
  code: string;
  name: string;
  active: boolean;
  discount_amount: number;
  is_percent: boolean;
  apply_to_all: boolean;
  product_id?: number | null;
  assigned_user_id?: number | null;
  min_order_value?: number;
  max_discount_amount?: number | null;
  starts_at?: string | null;
  expires_at?: string | null;
  usage_limit?: number | null;
  attribute?: string;
  operator?: string;
  value?: string;
}

export interface GrantCouponPayload {
  user_ids: number[];
  code_prefix?: string;
  name: string;
  discount_amount: number;
  is_percent: boolean;
  apply_to_all: boolean;
  product_id?: number | null;
  min_order_value?: number;
  max_discount_amount?: number | null;
  starts_at?: string | null;
  expires_at?: string | null;
  usage_limit?: number | null;
}

export interface CouponItemApi {
  id: number;
  code: string;
  name: string;
  discount_amount: number;
  is_percent: boolean;
  description?: string;
  reason?: string | null;
  applyToAll?: boolean;
  productId?: number | null;
  couponType?: string;
  productName?: string | null;
  applicableScope?: string;
  min_order_value?: number;
  max_discount_amount?: number | null;
  starts_at?: string | null;
  expires_at?: string | null;
  usage_limit?: number | null;
  used_count?: number;
  assigned_to_user?: boolean;
}

export interface CouponAvailableApiResponse {
  valid: CouponItemApi[];
  invalid: CouponItemApi[];
}

export interface OrderCalculationApiResponse {
  sub_total: number;
  product_discount: number;
  global_discount: number;
  coupon_code?: string | null;
  total_money: number;
}

export const couponService = {
  getAllAdmin: (params?: {
    keyword?: string;
    active?: boolean;
    page?: number;
    limit?: number;
  }): Promise<BackendPageResponse<CouponApiResponse>> =>
    apiClient.get('/coupons/admin/get-all', { params }),

  create: (payload: CouponPayload): Promise<BackendResponseObject<CouponApiResponse>> =>
    apiClient.post('/coupons/admin/create', payload),

  update: (
    id: number | string,
    payload: Partial<CouponPayload>
  ): Promise<BackendResponseObject<CouponApiResponse>> =>
    apiClient.patch(`/coupons/admin/update/${id}`, payload),

  delete: (id: number | string): Promise<BackendResponseObject<null>> =>
    apiClient.delete(`/coupons/admin/delete/${id}`),

  grantToUsers: (
    payload: GrantCouponPayload
  ): Promise<BackendResponseObject<CouponApiResponse[]>> =>
    apiClient.post('/coupons/admin/grant', payload),

  getMyCoupons: (): Promise<BackendResponseObject<CouponApiResponse[]>> =>
    apiClient.get('/coupons/user/my-coupons'),

  calculateValue: (
    payload: Partial<CreateOrderPayload>
  ): Promise<BackendResponseObject<OrderCalculationApiResponse>> =>
    apiClient.post('/coupons/user/calculate', payload),

  getAvailable: (
    items: OrderCartItemPayload[]
  ): Promise<BackendResponseObject<CouponAvailableApiResponse>> =>
    apiClient.post('/coupons/user/available', { items }),
};
