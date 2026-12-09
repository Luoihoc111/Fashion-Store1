import React from 'react';
import { Order, OrderStatus } from '@/types';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { formatCurrency, formatDate } from '@/lib/utils';
import {
  Clock,
  Package,
  Truck,
  CheckCircle2,
  XCircle,
  CreditCard,
  MapPin,
  User,
  Phone,
  Mail,
} from 'lucide-react';

interface OrderDetailModalProps {
  order: Order | null;
  isOpen: boolean;
  onClose: () => void;
  onUpdateStatus: (id: string, status: OrderStatus) => void;
}

export const OrderDetailModal: React.FC<OrderDetailModalProps> = ({
  order,
  isOpen,
  onClose,
  onUpdateStatus,
}) => {
  if (!order) return null;

  const statusSteps: { status: OrderStatus; label: string; icon: React.ReactNode }[] = [
    { status: 'pending', label: 'Chờ duyệt', icon: <Clock className="h-4 w-4" /> },
    { status: 'processing', label: 'Đang xử lý', icon: <Package className="h-4 w-4" /> },
    { status: 'shipped', label: 'Đang giao', icon: <Truck className="h-4 w-4" /> },
    { status: 'delivered', label: 'Đã nhận', icon: <CheckCircle2 className="h-4 w-4" /> },
  ];

  const currentStepIndex = statusSteps.findIndex((s) => s.status === order.status);

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={`Chi tiết đơn hàng: ${order.orderNumber}`}
      description={`Tạo lúc ${formatDate(order.createdAt)}`}
      size="xl"
      footer={
        <div className="flex items-center justify-between w-full">
          {/* Quick status change buttons */}
          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-500 hidden sm:inline">Đổi trạng thái:</span>
            {order.status !== 'delivered' && order.status !== 'cancelled' && (
              <>
                {order.status === 'pending' && (
                  <Button
                    size="sm"
                    variant="primary"
                    onClick={() => onUpdateStatus(order.id, 'processing')}
                  >
                    Duyệt đơn
                  </Button>
                )}
                {order.status === 'processing' && (
                  <Button
                    size="sm"
                    variant="primary"
                    onClick={() => onUpdateStatus(order.id, 'shipped')}
                  >
                    Giao cho ĐVVC
                  </Button>
                )}
                {order.status === 'shipped' && (
                  <Button
                    size="sm"
                    variant="primary"
                    onClick={() => onUpdateStatus(order.id, 'delivered')}
                  >
                    Xác nhận giao thành công
                  </Button>
                )}
                <Button
                  size="sm"
                  variant="danger"
                  onClick={() => onUpdateStatus(order.id, 'cancelled')}
                >
                  Hủy đơn
                </Button>
              </>
            )}
          </div>
          <Button variant="outline" size="sm" onClick={onClose}>
            Đóng
          </Button>
        </div>
      }
    >
      <div className="space-y-6">
        {/* Status Progress Timeline */}
        {order.status === 'cancelled' ? (
          <div className="flex items-center gap-2 p-3 bg-rose-50 text-rose-700 rounded-[12px] border border-rose-200 dark:bg-rose-950/40 dark:text-rose-400 dark:border-rose-900">
            <XCircle className="h-5 w-5" />
            <span className="text-xs font-bold">Đơn hàng này đã bị hủy bỏ.</span>
          </div>
        ) : (
          <div className="py-2">
            <div className="flex items-center justify-between">
              {statusSteps.map((step, idx) => {
                const isPassed = currentStepIndex >= idx;
                const isCurrent = currentStepIndex === idx;

                return (
                  <div key={step.status} className="flex flex-1 items-center">
                    <div className="flex flex-col items-center flex-1">
                      <div
                        className={`flex h-9 w-9 items-center justify-center rounded-full border-2 transition ${
                          isPassed
                            ? 'border-blue-600 bg-blue-600 text-white'
                            : 'border-slate-200 bg-white text-slate-400 dark:border-slate-800 dark:bg-slate-900'
                        } ${isCurrent ? 'ring-4 ring-blue-500/20' : ''}`}
                      >
                        {step.icon}
                      </div>
                      <span
                        className={`mt-1.5 text-[11px] font-semibold ${
                          isPassed
                            ? 'text-blue-600 dark:text-blue-400'
                            : 'text-slate-400 dark:text-slate-500'
                        }`}
                      >
                        {step.label}
                      </span>
                    </div>

                    {idx < statusSteps.length - 1 && (
                      <div
                        className={`h-1 flex-1 -mt-5 transition ${
                          currentStepIndex > idx
                            ? 'bg-blue-600'
                            : 'bg-slate-200 dark:bg-slate-800'
                        }`}
                      />
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* 2 Columns: Customer Info & Payment Info */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="p-4 rounded-[12px] border border-slate-200 bg-slate-50/60 dark:border-slate-800 dark:bg-slate-950/40 space-y-2.5">
            <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
              <User className="h-4 w-4 text-blue-600" />
              <span>Thông tin người nhận</span>
            </h4>
            <div className="text-xs space-y-1.5">
              <p className="font-semibold text-slate-900 dark:text-slate-100">
                {order.customerName}
              </p>
              <p className="text-slate-600 dark:text-slate-400 flex items-center gap-2">
                <Phone className="h-3.5 w-3.5 text-slate-400" /> {order.customerPhone}
              </p>
              <p className="text-slate-600 dark:text-slate-400 flex items-center gap-2">
                <Mail className="h-3.5 w-3.5 text-slate-400" /> {order.customerEmail}
              </p>
              <p className="text-slate-600 dark:text-slate-400 flex items-start gap-2 pt-1">
                <MapPin className="h-3.5 w-3.5 text-slate-400 shrink-0 mt-0.5" />
                <span>{order.customerAddress}</span>
              </p>
            </div>
          </div>

          <div className="p-4 rounded-[12px] border border-slate-200 bg-slate-50/60 dark:border-slate-800 dark:bg-slate-950/40 space-y-2.5">
            <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
              <CreditCard className="h-4 w-4 text-emerald-600" />
              <span>Thanh toán & Giao dịch</span>
            </h4>
            <div className="text-xs space-y-1.5">
              <div className="flex justify-between">
                <span className="text-slate-500">Hình thức:</span>
                <span className="font-semibold uppercase text-slate-800 dark:text-slate-200">
                  {order.paymentMethod}
                </span>
              </div>
              <div className="flex justify-between items-center">
                <span className="text-slate-500">Trạng thái thanh toán:</span>
                <Badge variant={order.paymentStatus === 'paid' ? 'success' : 'warning'}>
                  {order.paymentStatus === 'paid' ? 'Đã thanh toán' : 'Chưa thanh toán'}
                </Badge>
              </div>
              {order.notes && (
                <div className="pt-2 border-t border-slate-200 dark:border-slate-800">
                  <span className="text-slate-500">Ghi chú từ khách:</span>
                  <p className="italic text-slate-700 dark:text-slate-300 mt-0.5">
                    "{order.notes}"
                  </p>
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Order Items Table */}
        <div>
          <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100 mb-2">
            Sản phẩm trong đơn hàng ({order.items.length})
          </h4>
          <div className="border border-slate-200 rounded-[12px] overflow-hidden dark:border-slate-800">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 dark:bg-slate-800/50 text-slate-500 border-b border-slate-200 dark:border-slate-800">
                <tr>
                  <th className="py-2.5 px-3">Sản phẩm</th>
                  <th className="py-2.5 px-3">Phân loại</th>
                  <th className="py-2.5 px-3 text-right">Đơn giá</th>
                  <th className="py-2.5 px-3 text-center">SL</th>
                  <th className="py-2.5 px-3 text-right">Thành tiền</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60">
                {order.items.map((item) => (
                  <tr key={item.id}>
                    <td className="py-2.5 px-3">
                      <div className="flex items-center gap-2.5">
                        <img
                          src={item.productImage}
                          alt={item.productName}
                          className="h-10 w-10 rounded-[8px] object-cover border border-slate-200 dark:border-slate-800"
                        />
                        <span className="font-semibold text-slate-900 dark:text-slate-100">
                          {item.productName}
                        </span>
                      </div>
                    </td>
                    <td className="py-2.5 px-3 text-slate-500">
                      {item.size || item.color ? `${item.size || ''} / ${item.color || ''}` : '-'}
                    </td>
                    <td className="py-2.5 px-3 text-right font-medium">
                      {formatCurrency(item.price)}
                    </td>
                    <td className="py-2.5 px-3 text-center font-bold">{item.quantity}</td>
                    <td className="py-2.5 px-3 text-right font-bold text-slate-900 dark:text-slate-100">
                      {formatCurrency(item.price * item.quantity)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Pricing Summary */}
        <div className="flex justify-end">
          <div className="w-full max-w-xs space-y-1.5 text-xs">
            <div className="flex justify-between text-slate-500">
              <span>Tạm tính:</span>
              <span className="font-semibold text-slate-800 dark:text-slate-200">
                {formatCurrency(order.subtotal)}
              </span>
            </div>
            <div className="flex justify-between text-slate-500">
              <span>Giảm giá voucher:</span>
              <span className="font-semibold text-rose-600 dark:text-rose-400">
                -{formatCurrency(order.discount)}
              </span>
            </div>
            <div className="flex justify-between text-slate-500">
              <span>Phí vận chuyển:</span>
              <span className="font-semibold text-slate-800 dark:text-slate-200">
                {formatCurrency(order.shippingFee)}
              </span>
            </div>
            <div className="flex justify-between text-sm font-bold pt-2 border-t border-slate-200 dark:border-slate-800">
              <span>Tổng thanh toán:</span>
              <span className="text-blue-600 dark:text-blue-400">
                {formatCurrency(order.total)}
              </span>
            </div>
          </div>
        </div>
      </div>
    </Modal>
  );
};

