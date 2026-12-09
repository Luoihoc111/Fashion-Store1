import { create } from 'zustand';
import { Customer, CustomerTier, CustomerStatus } from '@/types';
import { toast } from './useToastStore';
import { authService } from '@/services';
import { mapUserToCustomer } from '@/lib/mappers';

interface CustomerState {
  customers: Customer[];
  isLoading: boolean;
  searchQuery: string;
  selectedTier: CustomerTier | 'all';
  selectedStatus: CustomerStatus | 'all';
  selectedCustomer: Customer | null;
  currentPage: number;
  pageSize: number;

  fetchCustomers: () => Promise<void>;
  setSearchQuery: (query: string) => void;
  setSelectedTier: (tier: CustomerTier | 'all') => void;
  setSelectedStatus: (status: CustomerStatus | 'all') => void;
  setSelectedCustomer: (customer: Customer | null) => void;
  setCurrentPage: (page: number) => void;

  updateCustomerTier: (id: string, tier: CustomerTier) => void;
  updateCustomerStatus: (id: string, status: CustomerStatus) => Promise<void>;
}

export const useCustomerStore = create<CustomerState>((set) => ({
  customers: [],
  isLoading: false,
  searchQuery: '',
  selectedTier: 'all',
  selectedStatus: 'all',
  selectedCustomer: null,
  currentPage: 1,
  pageSize: 5,

  fetchCustomers: async () => {
    set({ isLoading: true });
    try {
      const res = await authService.getAllUsers({ page: 0, limit: 100 });
      set({ customers: (res.data || []).map(mapUserToCustomer), isLoading: false });
    } catch {
      set({ isLoading: false });
    }
  },

  setSearchQuery: (searchQuery) => set({ searchQuery, currentPage: 1 }),
  setSelectedTier: (selectedTier) => set({ selectedTier, currentPage: 1 }),
  setSelectedStatus: (selectedStatus) => set({ selectedStatus, currentPage: 1 }),
  setSelectedCustomer: (selectedCustomer) => set({ selectedCustomer }),
  setCurrentPage: (currentPage) => set({ currentPage }),

  updateCustomerTier: (id, tier) => {
    set((state) => ({
      customers: state.customers.map((c) => (c.id === id ? { ...c, tier } : c)),
      selectedCustomer:
        state.selectedCustomer?.id === id
          ? { ...state.selectedCustomer, tier }
          : state.selectedCustomer,
    }));
    toast.success(`Đã nâng hạng thành viên lên ${tier}`);
  },

  updateCustomerStatus: async (id, status) => {
    try {
      const active = status === 'active' ? 1 : 0;
      await authService.toggleUserBlock(id, active);
      set((state) => ({
        customers: state.customers.map((c) => (c.id === id ? { ...c, status } : c)),
        selectedCustomer:
          state.selectedCustomer?.id === id
            ? { ...state.selectedCustomer, status }
            : state.selectedCustomer,
      }));
      toast.info(`Đã đổi trạng thái khách hàng sang ${status}`);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể cập nhật trạng thái khách hàng.');
    }
  },
}));

