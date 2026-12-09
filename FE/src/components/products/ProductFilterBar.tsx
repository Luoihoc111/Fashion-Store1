import React from 'react';
import { Search, Plus } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { ProductStatus } from '@/types';
import { ProductSortField, SortOrder } from '@/store/useProductStore';
import { useCategoryStore } from '@/store/useCategoryStore';

interface ProductFilterBarProps {
  searchQuery: string;
  onSearchChange: (q: string) => void;
  selectedCategory: string;
  onCategoryChange: (cat: string) => void;
  selectedStatus: ProductStatus | 'all';
  onStatusChange: (status: ProductStatus | 'all') => void;
  sortField: ProductSortField;
  sortOrder: SortOrder;
  onSortChange: (field: ProductSortField, order: SortOrder) => void;
  onAddNew: () => void;
}

export const ProductFilterBar: React.FC<ProductFilterBarProps> = ({
  searchQuery,
  onSearchChange,
  selectedCategory,
  onCategoryChange,
  selectedStatus,
  onStatusChange,
  sortField,
  sortOrder,
  onSortChange,
  onAddNew,
}) => {
  const { categories } = useCategoryStore();

  return (
    <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-3 bg-white p-4 rounded-[14px] border border-slate-200 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      {/* Left: Search input */}
      <div className="relative flex-1 max-w-md">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
        <input
          type="text"
          placeholder="Tìm sản phẩm theo tên, SKU..."
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          className="w-full rounded-[10px] border border-slate-200 bg-slate-50 py-1.5 pl-9 pr-3 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100"
        />
      </div>

      {/* Right Filters & Sort */}
      <div className="flex flex-wrap items-center gap-2">
        {/* Category dropdown */}
        <select
          value={selectedCategory}
          onChange={(e) => onCategoryChange(e.target.value)}
          className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
        >
          <option value="all">Tất cả ngành hàng</option>
          {categories.map((c) => (
            <option key={c.id} value={c.name}>
              {c.name}
            </option>
          ))}
        </select>

        {/* Status dropdown */}
        <select
          value={selectedStatus}
          onChange={(e) => onStatusChange(e.target.value as ProductStatus | 'all')}
          className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
        >
          <option value="all">Tất cả trạng thái</option>
          <option value="in_stock">Còn hàng</option>
          <option value="low_stock">Sắp hết</option>
          <option value="out_of_stock">Hết hàng</option>
        </select>

        {/* Sort dropdown */}
        <select
          value={`${sortField}-${sortOrder}`}
          onChange={(e) => {
            const [field, order] = e.target.value.split('-') as [ProductSortField, SortOrder];
            onSortChange(field, order);
          }}
          className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
        >
          <option value="createdAt-desc">Mới nhất trước</option>
          <option value="createdAt-asc">Cũ nhất trước</option>
          <option value="price-desc">Giá: Cao đến Thấp</option>
          <option value="price-asc">Giá: Thấp đến Cao</option>
          <option value="salesCount-desc">Bán chạy nhất</option>
          <option value="stock-desc">Tồn kho nhiều nhất</option>
        </select>

        {/* Add Product Button */}
        <Button
          onClick={onAddNew}
          size="sm"
          leftIcon={<Plus className="h-4 w-4" />}
          className="ml-auto lg:ml-0"
        >
          Thêm sản phẩm
        </Button>
      </div>
    </div>
  );
};

