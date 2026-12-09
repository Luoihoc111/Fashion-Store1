import React from 'react';
import { Customer, CustomerTier } from '@/types';
import { formatCurrency, formatDateOnly } from '@/lib/utils';
import { Badge } from '@/components/common/Badge';
import { Eye, ShieldCheck } from 'lucide-react';

interface CustomerTableProps {
  customers: Customer[];
  onView: (customer: Customer) => void;
  onToggleStatus: (id: string, currentStatus: string) => void;
}

export const CustomerTable: React.FC<CustomerTableProps> = ({
  customers,
  onView,
  onToggleStatus,
}) => {
  const getTierBadge = (tier: CustomerTier) => {
    switch (tier) {
      case 'Diamond':
        return <Badge variant="purple">Diamond</Badge>;
      case 'Gold':
        return <Badge variant="warning">Gold</Badge>;
      case 'Silver':
        return <Badge variant="neutral">Silver</Badge>;
      case 'Bronze':
        return <Badge variant="info">Bronze</Badge>;
    }
  };

  return (
    <div className="rounded-[14px] border border-slate-200 bg-white shadow-sm overflow-hidden dark:border-slate-800 dark:bg-slate-900">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-slate-50 text-[11px] font-bold text-slate-500 uppercase tracking-wider dark:bg-slate-800/60 dark:text-slate-400 border-b border-slate-200 dark:border-slate-800">
            <tr>
              <th className="py-3 px-4">Khách hàng</th>
              <th className="py-3 px-3">Liên hệ</th>
              <th className="py-3 px-3">Hạng thành viên</th>
              <th className="py-3 px-3">Tổng đơn</th>
              <th className="py-3 px-3">Tổng chi tiêu</th>
              <th className="py-3 px-3">Trạng thái</th>
              <th className="py-3 px-3">Ngày gia nhập</th>
              <th className="py-3 px-4 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 font-medium">
            {customers.length === 0 ? (
              <tr>
                <td colSpan={8} className="py-12 text-center text-slate-400">
                  Không tìm thấy khách hàng nào.
                </td>
              </tr>
            ) : (
              customers.map((c) => (
                <tr
                  key={c.id}
                  className="hover:bg-slate-50/80 dark:hover:bg-slate-800/40 transition-colors"
                >
                  <td className="py-3 px-4">
                    <div className="flex items-center gap-3">
                      <img
                        src={c.avatar}
                        alt={c.name}
                        className="h-10 w-10 rounded-full object-cover ring-1 ring-slate-200 dark:ring-slate-700 shrink-0"
                      />
                      <div className="min-w-0">
                        <button
                          onClick={() => onView(c)}
                          className="font-bold text-slate-900 hover:text-blue-600 dark:text-slate-100 dark:hover:text-blue-400 transition"
                        >
                          {c.name}
                        </button>
                        <p className="text-[11px] text-slate-400 truncate max-w-[180px]">
                          {c.address}
                        </p>
                      </div>
                    </div>
                  </td>
                  <td className="py-3 px-3">
                    <div className="text-slate-700 dark:text-slate-300">{c.phone}</div>
                    <div className="text-[11px] text-slate-400 truncate max-w-[140px]">
                      {c.email}
                    </div>
                  </td>
                  <td className="py-3 px-3">{getTierBadge(c.tier)}</td>
                  <td className="py-3 px-3 font-semibold text-slate-800 dark:text-slate-200">
                    {c.totalOrders} đơn
                  </td>
                  <td className="py-3 px-3 font-bold text-blue-600 dark:text-blue-400">
                    {formatCurrency(c.totalSpent)}
                  </td>
                  <td className="py-3 px-3">
                    <Badge variant={c.status === 'active' ? 'success' : 'neutral'}>
                      {c.status === 'active' ? 'Hoạt động' : 'Tạm khóa'}
                    </Badge>
                  </td>
                  <td className="py-3 px-3 text-slate-400">{formatDateOnly(c.joinedAt)}</td>
                  <td className="py-3 px-4 text-right">
                    <div className="inline-flex items-center gap-1">
                      <button
                        onClick={() => onView(c)}
                        className="rounded-[8px] p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800 dark:hover:text-blue-400 transition"
                        title="Xem chi tiết khách hàng"
                      >
                        <Eye className="h-4 w-4" />
                      </button>
                      <button
                        onClick={() =>
                          onToggleStatus(c.id, c.status === 'active' ? 'inactive' : 'active')
                        }
                        className="rounded-[8px] p-1.5 text-slate-500 hover:bg-slate-100 hover:text-amber-600 dark:hover:bg-slate-800 dark:hover:text-amber-400 transition"
                        title="Đổi trạng thái"
                      >
                        <ShieldCheck className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};

