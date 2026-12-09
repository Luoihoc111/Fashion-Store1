import apiClient from '@/lib/axios';

export const shippingService = {
  calculateFee: (payload: Record<string, unknown>): Promise<unknown> =>
    apiClient.post('/Shipping', payload),
};
