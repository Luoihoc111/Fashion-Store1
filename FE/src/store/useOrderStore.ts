import { create } from 'zustand';
import { Order, OrderStatus } from '@/types';
import { toast } from './useToastStore';
import { orderService } from '@/services';
import { mapOrderToAdmin } from '@/lib/mappers';

interface OrderState {
  orders: Order[];
  isLoading: boolean;
  searchQuery: string;
  selectedStatus: OrderStatus | 'all';
  selectedDateRange: 'all' | 'today' | '7d' | '30d';
  selectedOrder: Order | null;
  currentPage: number;
  pageSize: number;

  fetchOrders: () => Promise<void>;
  setSearchQuery: (query: string) => void;
  setSelectedStatus: (status: OrderStatus | 'all') => void;
  setSelectedDateRange: (range: 'all' | 'today' | '7d' | '30d') => void;
  setSelectedOrder: (order: Order | null) => void;
  setCurrentPage: (page: number) => void;

  updateOrderStatus: (id: string, status: OrderStatus) => Promise<void>;
  deleteOrder: (id: string) => void;
}

export const useOrderStore = create<OrderState>((set) => ({
  orders: [],
  isLoading: false,
  searchQuery: '',
  selectedStatus: 'all',
  selectedDateRange: 'all',
  selectedOrder: null,
  currentPage: 1,
  pageSize: 5,

  fetchOrders: async () => {
    set({ isLoading: true });
    try {
      const res = await orderService.getAllAdmin({ page: 0, limit: 100 });
      set({ orders: (res.data || []).map(mapOrderToAdmin), isLoading: false });
    } catch {
      set({ isLoading: false });
    }
  },

  setSearchQuery: (searchQuery) => set({ searchQuery, currentPage: 1 }),
  setSelectedStatus: (selectedStatus) => set({ selectedStatus, currentPage: 1 }),
  setSelectedDateRange: (selectedDateRange) => set({ selectedDateRange, currentPage: 1 }),
  setSelectedOrder: (selectedOrder) => set({ selectedOrder }),
  setCurrentPage: (currentPage) => set({ currentPage }),

  updateOrderStatus: async (id, status) => {
    try {
      const reason = status === 'cancelled' ? 'Admin hủy đơn hàng' : undefined;
      const res = await orderService.updateStatus(id, status.toUpperCase(), reason);
      const updatedFromServer = res?.data ? mapOrderToAdmin(res.data) : null;
      set((state) => {
        const updatedOrders = state.orders.map((o) =>
          o.id === id
            ? updatedFromServer || { ...o, status, updatedAt: new Date().toISOString() }
            : o
        );
        const updatedSelected =
          state.selectedOrder?.id === id
            ? updatedFromServer || {
                ...state.selectedOrder,
                status,
                updatedAt: new Date().toISOString(),
              }
            : state.selectedOrder;

        return { orders: updatedOrders, selectedOrder: updatedSelected };
      });
      toast.success(`Đã cập nhật trạng thái đơn hàng sang "${status}"`);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể cập nhật trạng thái đơn hàng.');
    }
  },

  deleteOrder: (id) => {
    set((state) => ({
      orders: state.orders.filter((o) => o.id !== id),
      selectedOrder: state.selectedOrder?.id === id ? null : state.selectedOrder,
    }));
    toast.info('Đã xóa đơn hàng khỏi danh sách.');
  },
}));

