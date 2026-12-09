import React from 'react';
import { Order, OrderStatus } from '@/types';
import { formatCurrency, formatDate } from '@/lib/utils';
import { Badge } from '@/components/common/Badge';
import { Eye, Trash2 } from 'lucide-react';

interface OrderTableProps {
  orders: Order[];
  onView: (order: Order) => void;
  onDelete: (id: string) => void;
}

export const OrderTable: React.FC<OrderTableProps> = ({ orders, onView, onDelete }) => {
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
    <div className="rounded-[14px] border border-slate-200 bg-white shadow-sm overflow-hidden dark:border-slate-800 dark:bg-slate-900">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-slate-50 text-[11px] font-bold text-slate-500 uppercase tracking-wider dark:bg-slate-800/60 dark:text-slate-400 border-b border-slate-200 dark:border-slate-800">
            <tr>
              <th className="py-3 px-4">Mã Đơn Hàng</th>
              <th className="py-3 px-3">Khách hàng</th>
              <th className="py-3 px-3">Sản phẩm</th>
              <th className="py-3 px-3">Thời gian đặt</th>
              <th className="py-3 px-3">Số món</th>
              <th className="py-3 px-3">Tổng tiền</th>
              <th className="py-3 px-3">Thanh toán</th>
              <th className="py-3 px-3">Trạng thái đơn</th>
              <th className="py-3 px-4 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 font-medium">
            {orders.length === 0 ? (
              <tr>
                <td colSpan={9} className="py-12 text-center text-slate-400">
                  Không tìm thấy đơn hàng nào phù hợp với bộ lọc.
                </td>
              </tr>
            ) : (
              orders.map((order) => {
                const totalItemCount = order.items.reduce((acc, i) => acc + i.quantity, 0);
                const productNames =
                  order.items.length > 0
                    ? order.items.map((i) => `${i.productName} (x${i.quantity})`).join(', ')
                    : '—';

                return (
                  <tr
                    key={order.id}
                    className="hover:bg-slate-50/80 dark:hover:bg-slate-800/40 transition-colors"
                  >
                    <td className="py-3 px-4">
                      <button
                        onClick={() => onView(order)}
                        className="font-bold text-blue-600 hover:underline dark:text-blue-400"
                      >
                        {order.orderNumber}
                      </button>
                    </td>
                    <td className="py-3 px-3">
                      <div className="font-semibold text-slate-900 dark:text-slate-100">
                        {order.customerName}
                      </div>
                      <div className="text-[11px] text-slate-400">{order.customerPhone}</div>
                    </td>
                    <td className="py-3 px-3 max-w-[220px]">
                      <div
                        className="text-slate-800 dark:text-slate-200 font-medium line-clamp-2"
                        title={productNames}
                      >
                        {productNames}
                      </div>
                    </td>
                    <td className="py-3 px-3 text-slate-500 dark:text-slate-400">
                      {formatDate(order.createdAt)}
                    </td>
                    <td className="py-3 px-3 font-semibold text-slate-700 dark:text-slate-300">
                      {totalItemCount} món
                    </td>
                    <td className="py-3 px-3 font-bold text-slate-900 dark:text-slate-100">
                      {formatCurrency(order.total)}
                    </td>
                    <td className="py-3 px-3">
                      <Badge variant={order.paymentStatus === 'paid' ? 'success' : 'neutral'}>
                        {order.paymentStatus === 'paid' ? 'Đã trả' : 'Chưa trả'}
                      </Badge>
                    </td>
                    <td className="py-3 px-3">{getStatusBadge(order.status)}</td>
                    <td className="py-3 px-4 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          onClick={() => onView(order)}
                          className="rounded-[8px] p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800 dark:hover:text-blue-400 transition"
                          title="Xem chi tiết đơn hàng"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => onDelete(order.id)}
                          className="rounded-[8px] p-1.5 text-slate-500 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40 dark:hover:text-rose-400 transition"
                          title="Xóa đơn hàng"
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

