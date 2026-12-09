import apiClient from '@/lib/axios';
import { OrderCartItemPayload } from './orderService';

export const cartService = {
  verifyCart: (items: OrderCartItemPayload[]): Promise<unknown> =>
    apiClient.post('/cart/public/verify', { items }),
};
