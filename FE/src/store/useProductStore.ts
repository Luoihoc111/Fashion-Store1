import { create } from 'zustand';
import { Product, ProductStatus } from '@/types';
import { toast } from './useToastStore';
import { useCategoryStore } from './useCategoryStore';
import { productService, ProductSizeApi } from '@/services';
import { mapProductToAdmin } from '@/lib/mappers';

export type ProductSortField = 'name' | 'price' | 'stock' | 'createdAt' | 'salesCount';
export type SortOrder = 'asc' | 'desc';

interface ProductState {
  products: Product[];
  isLoading: boolean;
  searchQuery: string;
  selectedCategory: string;
  selectedStatus: ProductStatus | 'all';
  sortField: ProductSortField;
  sortOrder: SortOrder;
  currentPage: number;
  pageSize: number;

  // Actions
  fetchProducts: () => Promise<void>;
  setSearchQuery: (query: string) => void;
  setSelectedCategory: (category: string) => void;
  setSelectedStatus: (status: ProductStatus | 'all') => void;
  setSorting: (field: ProductSortField, order: SortOrder) => void;
  setCurrentPage: (page: number) => void;
  setPageSize: (size: number) => void;

  addProduct: (product: Omit<Product, 'id' | 'createdAt' | 'salesCount' | 'rating'>) => Promise<void>;
  updateProduct: (id: string, updates: Partial<Product>) => Promise<void>;
  deleteProduct: (id: string) => Promise<void>;
  deleteMultipleProducts: (ids: string[]) => Promise<void>;
}

export const useProductStore = create<ProductState>((set) => ({
  products: [],
  isLoading: false,
  searchQuery: '',
  selectedCategory: 'all',
  selectedStatus: 'all',
  sortField: 'createdAt',
  sortOrder: 'desc',
  currentPage: 1,
  pageSize: 6,

  fetchProducts: async () => {
    set({ isLoading: true });
    try {
      const res = await productService.search({ page: 0, limit: 200 });
      set({ products: (res.data || []).map(mapProductToAdmin), isLoading: false });
    } catch {
      set({ isLoading: false });
    }
  },

  setSearchQuery: (searchQuery) => set({ searchQuery, currentPage: 1 }),
  setSelectedCategory: (selectedCategory) => set({ selectedCategory, currentPage: 1 }),
  setSelectedStatus: (selectedStatus) => set({ selectedStatus, currentPage: 1 }),
  setSorting: (sortField, sortOrder) => set({ sortField, sortOrder }),
  setCurrentPage: (currentPage) => set({ currentPage }),
  setPageSize: (pageSize) => set({ pageSize, currentPage: 1 }),

  addProduct: async (data) => {
    try {
      const categories = useCategoryStore.getState().categories;
      const matchedCat =
        categories.find((c) => c.name.toLowerCase() === (data.category || '').toLowerCase()) ||
        categories[0];

      const formData = new FormData();
      formData.append('name', data.name);
      formData.append('price', String(data.originalPrice ?? data.price));
      formData.append('originalPrice', String(data.price));
      formData.append('description', data.description || '');
      if (data.subCategory) formData.append('subCategory', data.subCategory);
      if (data.brand) formData.append('brand', data.brand);
      if (data.gender) formData.append('gender', data.gender);
      if (data.image) formData.append('thumbnailUrl', data.image);
      if (matchedCat?.id) {
        formData.append('categoryId', String(matchedCat.id));
        formData.append(
          'productType',
          matchedCat.name.toLowerCase().includes('giày') ? 'SHOES' : 'CLOTHING'
        );
      }
      formData.append('active', 'true');
      formData.append('sizeQuantities[0].sizeName', 'Standard');
      formData.append('sizeQuantities[0].quantity', String(data.stock ?? 0));

      const created = await productService.create(formData);
      const mapped = mapProductToAdmin(created);
      set((state) => ({ products: [mapped, ...state.products] }));
      toast.success(`Đã thêm sản phẩm "${mapped.name}" vào database!`);
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể tạo sản phẩm.');
    }
  },

  updateProduct: async (id, updates) => {
    try {
      const categories = useCategoryStore.getState().categories;
      const matchedCat = categories.find(
        (c) => c.name.toLowerCase() === (updates.category || '').toLowerCase()
      );

      let existingSizes: ProductSizeApi[] = [];
      try {
        const detail = await productService.getById(id);
        existingSizes = detail.sizes || [];
      } catch {
        existingSizes = [];
      }

      const formData = new FormData();
      if (updates.name) formData.append('name', updates.name);
      if (updates.price !== undefined) {
        formData.append('price', String(updates.originalPrice ?? updates.price));
        formData.append('originalPrice', String(updates.price));
      }
      if (updates.description !== undefined) {
        formData.append('description', updates.description);
      }
      if (updates.subCategory !== undefined) {
        formData.append('subCategory', updates.subCategory);
      }
      if (updates.brand !== undefined) {
        formData.append('brand', updates.brand);
      }
      if (updates.gender !== undefined) {
        formData.append('gender', updates.gender);
      }
      if (updates.image) {
        formData.append('thumbnailUrl', updates.image);
      }
      if (matchedCat?.id) {
        formData.append('categoryId', String(matchedCat.id));
        formData.append(
          'productType',
          matchedCat.name.toLowerCase().includes('giày') ? 'SHOES' : 'CLOTHING'
        );
      }

      if (updates.stock !== undefined) {
        const totalStock = Math.max(0, Math.round(updates.stock));
        if (existingSizes.length > 0) {
          const perSize = Math.floor(totalStock / existingSizes.length);
          const remainder = totalStock % existingSizes.length;
          existingSizes.forEach((sz, idx) => {
            const qty = perSize + (idx === 0 ? remainder : 0);
            formData.append(`sizeQuantities[${idx}].sizeName`, sz.name || sz.size_name || `Size-${idx + 1}`);
            formData.append(`sizeQuantities[${idx}].quantity`, String(qty));
            if (sz.color) {
              formData.append(`sizeQuantities[${idx}].color`, sz.color);
            }
          });
        } else {
          formData.append('sizeQuantities[0].sizeName', 'Standard');
          formData.append('sizeQuantities[0].quantity', String(totalStock));
        }
      }

      const saved = await productService.update(id, formData);
      const mapped = mapProductToAdmin(saved);
      set((state) => ({
        products: state.products.map((p) => (p.id === id ? mapped : p)),
      }));
      toast.success('Đã lưu thay đổi sản phẩm vào database!');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể cập nhật sản phẩm.');
    }
  },

  deleteProduct: async (id) => {
    try {
      await productService.delete(id);
      set((state) => ({
        products: state.products.filter((p) => p.id !== id),
      }));
      toast.info('Đã xóa sản phẩm thành công!');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể xóa sản phẩm.');
    }
  },

  deleteMultipleProducts: async (ids) => {
    try {
      await Promise.all(ids.map((id) => productService.delete(id)));
      set((state) => ({
        products: state.products.filter((p) => !ids.includes(p.id)),
      }));
      toast.info(`Đã xóa ${ids.length} sản phẩm được chọn.`);
    } catch {
      toast.error('Có lỗi khi xóa một số sản phẩm.');
    }
  },
}));

