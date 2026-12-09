import React from 'react';
import { Link } from 'react-router-dom';
import { Order, OrderStatus } from '@/types';
import { formatCurrency, formatDateOnly } from '@/lib/utils';
import { Badge } from '@/components/common/Badge';
import { Eye, ArrowUpRight } from 'lucide-react';

interface RecentOrdersTableProps {
  orders: Order[];
  onViewOrder: (order: Order) => void;
}

export const RecentOrdersTable: React.FC<RecentOrdersTableProps> = ({
  orders,
  onViewOrder,
}) => {
  const getStatusBadge = (status: OrderStatus) => {
    switch (status) {
      case 'delivered':
        return <Badge variant="success">Đã giao</Badge>;
      case 'shipped':
        return <Badge variant="info">Đang vận chuyển</Badge>;
      case 'processing':
        return <Badge variant="warning">Đang xử lý</Badge>;
      case 'pending':
        return <Badge variant="neutral">Chờ duyệt</Badge>;
      case 'cancelled':
        return <Badge variant="error">Đã hủy</Badge>;
    }
  };

  return (
    <div className="rounded-[14px] border border-slate-200 bg-white p-5 sm:p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      <div className="flex items-center justify-between pb-4 border-b border-slate-100 dark:border-slate-800">
        <div>
          <h3 className="text-base font-bold text-slate-900 dark:text-slate-100">
            Đơn hàng mới nhất
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Cập nhật theo thời gian thực
          </p>
        </div>
        <Link
          to="/admin/orders"
          className="inline-flex items-center gap-1 text-xs font-bold text-blue-600 hover:text-blue-700 dark:text-blue-400 transition"
        >
          <span>Xem tất cả</span>
          <ArrowUpRight className="h-3.5 w-3.5" />
        </Link>
      </div>

      <div className="mt-4 overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-slate-50 text-[11px] font-bold text-slate-500 uppercase tracking-wider dark:bg-slate-800/50 dark:text-slate-400">
            <tr>
              <th className="py-2.5 px-3 rounded-l-[8px]">Mã Đơn</th>
              <th className="py-2.5 px-3">Khách hàng</th>
              <th className="py-2.5 px-3">Ngày đặt</th>
              <th className="py-2.5 px-3">Tổng tiền</th>
              <th className="py-2.5 px-3">Trạng thái</th>
              <th className="py-2.5 px-3 rounded-r-[8px] text-right">Chi tiết</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 font-medium">
            {orders.slice(0, 5).map((order) => (
              <tr
                key={order.id}
                className="hover:bg-slate-50/60 dark:hover:bg-slate-800/30 transition-colors"
              >
                <td className="py-3 px-3 font-bold text-blue-600 dark:text-blue-400">
                  {order.orderNumber}
                </td>
                <td className="py-3 px-3">
                  <div className="font-semibold text-slate-800 dark:text-slate-200">
                    {order.customerName}
                  </div>
                  <div className="text-[11px] text-slate-400 truncate max-w-[140px]">
                    {order.customerPhone}
                  </div>
                </td>
                <td className="py-3 px-3 text-slate-500 dark:text-slate-400">
                  {formatDateOnly(order.createdAt)}
                </td>
                <td className="py-3 px-3 font-bold text-slate-900 dark:text-slate-100">
                  {formatCurrency(order.total)}
                </td>
                <td className="py-3 px-3">{getStatusBadge(order.status)}</td>
                <td className="py-3 px-3 text-right">
                  <button
                    onClick={() => onViewOrder(order)}
                    className="rounded-[8px] p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800 dark:hover:text-blue-400 transition"
                    title="Xem chi tiết đơn hàng"
                  >
                    <Eye className="h-4 w-4" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

