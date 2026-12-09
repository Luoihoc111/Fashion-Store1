import React from 'react';
import { Product, ProductStatus } from '@/types';
import { formatCurrency, formatDateOnly } from '@/lib/utils';
import { Badge } from '@/components/common/Badge';
import { Edit2, Trash2, Star } from 'lucide-react';

interface ProductTableProps {
  products: Product[];
  selectedIds: string[];
  onToggleSelect: (id: string) => void;
  onToggleSelectAll: () => void;
  onEdit: (product: Product) => void;
  onDelete: (id: string) => void;
}

export const ProductTable: React.FC<ProductTableProps> = ({
  products,
  selectedIds,
  onToggleSelect,
  onToggleSelectAll,
  onEdit,
  onDelete,
}) => {
  const getStatusBadge = (status: ProductStatus) => {
    switch (status) {
      case 'in_stock':
        return <Badge variant="success">Còn hàng</Badge>;
      case 'low_stock':
        return <Badge variant="warning">Sắp hết</Badge>;
      case 'out_of_stock':
        return <Badge variant="error">Hết hàng</Badge>;
    }
  };

  const isAllSelected = products.length > 0 && selectedIds.length === products.length;

  return (
    <div className="rounded-[14px] border border-slate-200 bg-white shadow-sm overflow-hidden dark:border-slate-800 dark:bg-slate-900">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-slate-50 text-[11px] font-bold text-slate-500 uppercase tracking-wider dark:bg-slate-800/60 dark:text-slate-400 border-b border-slate-200 dark:border-slate-800">
            <tr>
              <th className="py-3 px-4 w-10">
                <input
                  type="checkbox"
                  checked={isAllSelected}
                  onChange={onToggleSelectAll}
                  className="rounded border-slate-300 text-blue-600 focus:ring-blue-500"
                />
              </th>
              <th className="py-3 px-3">Sản phẩm</th>
              <th className="py-3 px-3">Ngành hàng</th>
              <th className="py-3 px-3">Giá bán</th>
              <th className="py-3 px-3">Tồn kho</th>
              <th className="py-3 px-3">Đã bán</th>
              <th className="py-3 px-3">Trạng thái</th>
              <th className="py-3 px-3">Ngày tạo</th>
              <th className="py-3 px-4 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 font-medium">
            {products.length === 0 ? (
              <tr>
                <td colSpan={9} className="py-12 text-center text-slate-400">
                  Không tìm thấy sản phẩm nào phù hợp với bộ lọc.
                </td>
              </tr>
            ) : (
              products.map((product) => {
                const isSelected = selectedIds.includes(product.id);
                return (
                  <tr
                    key={product.id}
                    className={`hover:bg-slate-50/80 dark:hover:bg-slate-800/40 transition-colors ${
                      isSelected ? 'bg-blue-50/40 dark:bg-blue-950/20' : ''
                    }`}
                  >
                    <td className="py-3 px-4">
                      <input
                        type="checkbox"
                        checked={isSelected}
                        onChange={() => onToggleSelect(product.id)}
                        className="rounded border-slate-300 text-blue-600 focus:ring-blue-500"
                      />
                    </td>
                    <td className="py-3 px-3">
                      <div className="flex items-center gap-3">
                        <img
                          src={product.image}
                          alt={product.name}
                          onError={(e) => {
                            (e.currentTarget as HTMLImageElement).src =
                              'https://placehold.co/80x80?text=SP';
                          }}
                          className="h-10 w-10 rounded-[8px] object-cover border border-slate-200 dark:border-slate-800 shrink-0"
                        />
                        <div className="min-w-0">
                          <p className="font-bold text-slate-900 dark:text-slate-100 truncate max-w-[200px]">
                            {product.name}
                          </p>
                          <div className="flex items-center gap-2 text-[11px] text-slate-400">
                            <span>SKU: {product.sku}</span>
                            <span>•</span>
                            <span className="flex items-center gap-0.5 text-amber-500 font-semibold">
                              <Star className="h-3 w-3 fill-amber-500" />
                              {product.rating}
                            </span>
                          </div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-3 text-slate-600 dark:text-slate-300">
                      {product.category}
                    </td>
                    <td className="py-3 px-3">
                      <div className="font-bold text-slate-900 dark:text-slate-100">
                        {formatCurrency(product.price)}
                      </div>
                      {product.originalPrice && (
                        <div className="text-[10px] text-slate-400 line-through">
                          {formatCurrency(product.originalPrice)}
                        </div>
                      )}
                    </td>
                    <td className="py-3 px-3 font-semibold">
                      <span
                        className={
                          product.stock === 0
                            ? 'text-rose-600 dark:text-rose-400'
                            : product.stock <= 10
                            ? 'text-amber-600 dark:text-amber-400'
                            : 'text-slate-700 dark:text-slate-300'
                        }
                      >
                        {product.stock} chiếc
                      </span>
                    </td>
                    <td className="py-3 px-3 text-slate-600 dark:text-slate-300 font-semibold">
                      {product.salesCount}
                    </td>
                    <td className="py-3 px-3">{getStatusBadge(product.status)}</td>
                    <td className="py-3 px-3 text-slate-400">
                      {formatDateOnly(product.createdAt)}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          onClick={() => onEdit(product)}
                          className="rounded-[8px] p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800 dark:hover:text-blue-400 transition"
                          title="Sửa sản phẩm"
                        >
                          <Edit2 className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => onDelete(product.id)}
                          className="rounded-[8px] p-1.5 text-slate-500 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40 dark:hover:text-rose-400 transition"
                          title="Xóa sản phẩm"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};

