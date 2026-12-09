import React from 'react';
import { Product } from '@/types';
import { formatCurrency } from '@/lib/utils';
import { Star } from 'lucide-react';

interface TopProductsCardProps {
  products: Product[];
}

export const TopProductsCard: React.FC<TopProductsCardProps> = ({ products }) => {
  const sorted = [...products].sort((a, b) => b.salesCount - a.salesCount).slice(0, 5);

  return (
    <div className="rounded-[14px] border border-slate-200 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      <div className="pb-4 border-b border-slate-100 dark:border-slate-800">
        <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
          Sản phẩm bán chạy nhất
        </h3>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
          Top lượt bán và doanh thu cao trong tháng
        </p>
      </div>

      <div className="mt-4 space-y-3.5">
        {sorted.map((prod, idx) => (
          <div
            key={prod.id}
            className="flex items-center justify-between gap-3 p-2 rounded-[11px] hover:bg-slate-50 dark:hover:bg-slate-800/40 transition"
          >
            <div className="flex items-center gap-3 min-w-0">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-slate-100 text-[10px] font-bold text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                {idx + 1}
              </span>
              <img
                src={prod.image}
                alt={prod.name}
                className="h-11 w-11 shrink-0 rounded-[10px] object-cover border border-slate-200 dark:border-slate-800"
              />
              <div className="min-w-0">
                <p className="text-xs font-bold text-slate-900 dark:text-slate-100 truncate">
                  {prod.name}
                </p>
                <div className="flex items-center gap-2 text-[11px] text-slate-400">
                  <span>{prod.category}</span>
                  <span>•</span>
                  <div className="flex items-center gap-0.5 text-amber-500">
                    <Star className="h-3 w-3 fill-amber-500" />
                    <span>{prod.rating}</span>
                  </div>
                </div>
              </div>
            </div>

            <div className="text-right shrink-0">
              <p className="text-xs font-bold text-slate-900 dark:text-slate-100">
                {formatCurrency(prod.price)}
              </p>
              <p className="text-[11px] font-medium text-emerald-600 dark:text-emerald-400">
                {prod.salesCount} đã bán
              </p>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

