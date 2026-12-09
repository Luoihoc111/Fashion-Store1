import apiClient from '@/lib/axios';
import { BackendResponseObject } from './authService';

export interface VnPayCreatePaymentData {
  order_id: number;
  transaction_id: string;
  payment_url: string;
  amount: number;
  currency: string;
  gateway: string;
  status: string;
  expired_at?: string;
}

export const paymentService = {
  createPayment: (
    orderId: number | string,
    gateway: 'VNPAY' | 'ZALOPAY' | 'PAYPAL' | string,
    options?: { bankCode?: string; locale?: string }
  ): Promise<BackendResponseObject<VnPayCreatePaymentData>> =>
    apiClient.post(`/payment/user/create/${orderId}`, null, {
      params: {
        gateway,
        ...(options?.bankCode ? { bankCode: options.bankCode } : {}),
        ...(options?.locale ? { locale: options.locale } : {}),
      },
    }),

  getUserTransactionsByOrder: (orderId: number | string): Promise<BackendResponseObject<unknown>> =>
    apiClient.get(`/payment/user/transactions/order/${orderId}`),

  getUserTransaction: (transactionId: string): Promise<BackendResponseObject<unknown>> =>
    apiClient.get(`/payment/user/transactions/${transactionId}`),

  getUserTransactionHistory: (params?: {
    page?: number;
    limit?: number;
  }): Promise<BackendResponseObject<unknown>> =>
    apiClient.get('/payment/user/transactions/history', { params }),

  cancelUserTransaction: (transactionId: string): Promise<BackendResponseObject<unknown>> =>
    apiClient.patch(`/payment/user/transactions/${transactionId}/cancel`),

  // Admin
  getAllTransactionsAdmin: (params?: {
    page?: number;
    limit?: number;
    status?: string;
    gateway?: string;
  }): Promise<BackendResponseObject<unknown>> =>
    apiClient.get('/payment/admin/transactions', { params }),
};
