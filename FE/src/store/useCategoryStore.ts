import { create } from 'zustand';
import { Category } from '@/types';
import { toast } from './useToastStore';
import { categoryService } from '@/services';
import { mapCategoryToAdmin } from '@/lib/mappers';

interface CategoryState {
  categories: Category[];
  isLoading: boolean;
  searchQuery: string;
  selectedStatus: 'all' | 'active' | 'inactive';

  fetchCategories: () => Promise<void>;
  setSearchQuery: (query: string) => void;
  setSelectedStatus: (status: 'all' | 'active' | 'inactive') => void;

  addCategory: (category: Omit<Category, 'id' | 'createdAt' | 'productCount'>) => Promise<void>;
  updateCategory: (id: string, updates: Partial<Category>) => Promise<void>;
  deleteCategory: (id: string) => Promise<void>;
}

export const useCategoryStore = create<CategoryState>((set) => ({
  categories: [],
  isLoading: false,
  searchQuery: '',
  selectedStatus: 'all',

  fetchCategories: async () => {
    set({ isLoading: true });
    try {
      const res = await categoryService.getAll();
      set({ categories: (res.data || []).map(mapCategoryToAdmin), isLoading: false });
    } catch {
      set({ isLoading: false });
    }
  },

  setSearchQuery: (searchQuery) => set({ searchQuery }),
  setSelectedStatus: (selectedStatus) => set({ selectedStatus }),

  addCategory: async (data) => {
    try {
      const res = await categoryService.create({
        name: data.name,
        active: data.status === 'active',
      });
      const newCategory = mapCategoryToAdmin(res.data);
      set((state) => ({ categories: [...state.categories, newCategory] }));
      toast.success(`Đã tạo danh mục "${newCategory.name}"`);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể tạo danh mục.');
    }
  },

  updateCategory: async (id, updates) => {
    try {
      const res = await categoryService.update(id, {
        name: updates.name || '',
        active: updates.status ? updates.status === 'active' : undefined,
      });
      const updated = mapCategoryToAdmin(res.data);
      set((state) => ({
        categories: state.categories.map((c) => (c.id === id ? updated : c)),
      }));
      toast.success('Cập nhật danh mục thành công!');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể cập nhật danh mục.');
    }
  },

  deleteCategory: async (id) => {
    try {
      await categoryService.delete(id);
      set((state) => ({
        categories: state.categories.filter((c) => c.id !== id),
      }));
      toast.info('Đã xóa danh mục thành công!');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể xóa danh mục.');
    }
  },
}));

