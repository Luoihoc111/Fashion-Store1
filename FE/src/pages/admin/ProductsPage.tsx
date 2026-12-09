import React, { useState, useMemo, useEffect } from 'react';
import { useProductStore, ProductSortField, SortOrder } from '@/store/useProductStore';
import { useCategoryStore } from '@/store/useCategoryStore';
import { ProductFilterBar, ProductTable, ProductFormModal } from '@/components/products';
import { Pagination } from '@/components/common/Pagination';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { Product } from '@/types';
import { useDebounce } from '@/hooks/useDebounce';

export const ProductsPage: React.FC = () => {
  const {
    products,
    searchQuery,
    selectedCategory,
    selectedStatus,
    sortField,
    sortOrder,
    currentPage,
    pageSize,
    fetchProducts,
    setSearchQuery,
    setSelectedCategory,
    setSelectedStatus,
    setSorting,
    setCurrentPage,
    addProduct,
    updateProduct,
    deleteProduct,
    deleteMultipleProducts,
  } = useProductStore();

  const { fetchCategories } = useCategoryStore();

  useEffect(() => {
    fetchProducts();
    fetchCategories();
  }, [fetchProducts, fetchCategories]);

  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [isBatchDeleteOpen, setIsBatchDeleteOpen] = useState(false);

  const debouncedSearch = useDebounce(searchQuery, 300);

  // Filter & Sort Logic
  const filteredProducts = useMemo(() => {
    return products
      .filter((p) => {
        // Search filter
        const matchSearch =
          debouncedSearch === '' ||
          p.name.toLowerCase().includes(debouncedSearch.toLowerCase()) ||
          p.sku.toLowerCase().includes(debouncedSearch.toLowerCase());

        // Category filter
        const matchCat = selectedCategory === 'all' || p.category === selectedCategory;

        // Status filter
        const matchStatus = selectedStatus === 'all' || p.status === selectedStatus;

        return matchSearch && matchCat && matchStatus;
      })
      .sort((a, b) => {
        let compare = 0;
        if (sortField === 'name') {
          compare = a.name.localeCompare(b.name);
        } else if (sortField === 'price') {
          compare = a.price - b.price;
        } else if (sortField === 'stock') {
          compare = a.stock - b.stock;
        } else if (sortField === 'salesCount') {
          compare = a.salesCount - b.salesCount;
        } else if (sortField === 'createdAt') {
          compare = new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
        }
        return sortOrder === 'desc' ? -compare : compare;
      });
  }, [products, debouncedSearch, selectedCategory, selectedStatus, sortField, sortOrder]);

  // Pagination Slice
  const totalItems = filteredProducts.length;
  const paginatedProducts = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredProducts.slice(start, start + pageSize);
  }, [filteredProducts, currentPage, pageSize]);

  // Checkbox handlers
  const handleToggleSelect = (id: string) => {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const handleToggleSelectAll = () => {
    if (selectedIds.length === paginatedProducts.length) {
      setSelectedIds([]);
    } else {
      setSelectedIds(paginatedProducts.map((p) => p.id));
    }
  };

  const handleOpenAddModal = () => {
    setEditingProduct(null);
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (product: Product) => {
    setEditingProduct(product);
    setIsModalOpen(true);
  };

  const handleSubmitProduct = async (
    data: Omit<Product, 'id' | 'createdAt' | 'salesCount' | 'rating'>
  ) => {
    if (editingProduct) {
      await updateProduct(editingProduct.id, data);
    } else {
      await addProduct(data);
    }
  };

  return (
    <div className="space-y-5">
      {/* Page Title & Breadcrumb */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
            Quản lý Sản phẩm
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Danh sách tất cả các mặt hàng thời trang đang kinh doanh trong hệ thống
          </p>
        </div>

        {selectedIds.length > 0 && (
          <div className="flex items-center gap-2">
            <span className="text-xs font-semibold text-slate-600 dark:text-slate-400">
              Đã chọn: {selectedIds.length}
            </span>
            <button
              onClick={() => setIsBatchDeleteOpen(true)}
              className="rounded-[10px] bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white shadow-sm hover:bg-rose-700 transition"
            >
              Xóa các mục đã chọn
            </button>
          </div>
        )}
      </div>

      {/* Filter and Search Bar */}
      <ProductFilterBar
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        selectedCategory={selectedCategory}
        onCategoryChange={setSelectedCategory}
        selectedStatus={selectedStatus}
        onStatusChange={setSelectedStatus}
        sortField={sortField}
        sortOrder={sortOrder}
        onSortChange={setSorting}
        onAddNew={handleOpenAddModal}
      />

      {/* Products Table */}
      <ProductTable
        products={paginatedProducts}
        selectedIds={selectedIds}
        onToggleSelect={handleToggleSelect}
        onToggleSelectAll={handleToggleSelectAll}
        onEdit={handleOpenEditModal}
        onDelete={(id) => setDeletingId(id)}
      />

      {/* Pagination */}
      <Pagination
        currentPage={currentPage}
        totalItems={totalItems}
        pageSize={pageSize}
        onPageChange={setCurrentPage}
      />

      {/* Add / Edit Product Modal */}
      <ProductFormModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSubmit={handleSubmitProduct}
        initialData={editingProduct}
      />

      {/* Delete Single Product Confirmation */}
      <ConfirmDialog
        isOpen={Boolean(deletingId)}
        onClose={() => setDeletingId(null)}
        onConfirm={() => {
          if (deletingId) {
            deleteProduct(deletingId);
            setSelectedIds((prev) => prev.filter((id) => id !== deletingId));
            setDeletingId(null);
          }
        }}
        title="Xóa sản phẩm"
        message="Hành động này không thể hoàn tác. Sản phẩm này sẽ bị xóa vĩnh viễn khỏi cơ sở dữ liệu bán hàng."
      />

      {/* Batch Delete Confirmation */}
      <ConfirmDialog
        isOpen={isBatchDeleteOpen}
        onClose={() => setIsBatchDeleteOpen(false)}
        onConfirm={() => {
          deleteMultipleProducts(selectedIds);
          setSelectedIds([]);
          setIsBatchDeleteOpen(false);
        }}
        title="Xác nhận xóa hàng loạt"
        message={`Bạn có chắc chắn muốn xóa ${selectedIds.length} sản phẩm đã chọn không?`}
      />
    </div>
  );
};

