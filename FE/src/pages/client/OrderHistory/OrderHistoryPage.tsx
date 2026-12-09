import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Package,
  Truck,
  CheckCircle,
  Clock,
  RotateCcw,
  ArrowRight,
} from 'lucide-react';
import { ClientOrder } from '@/types';
import { useUser } from '@/context';
import { orderService, paymentService } from '@/services';
import { mapOrderToClient } from '@/lib/mappers';
import { toast } from '@/store';

export const OrderHistoryPage: React.FC = () => {
  const { user } = useUser();
  const [activeTab, setActiveTab] = useState('all');
  const [orders, setOrders] = useState<ClientOrder[]>([]);
  const [loading, setLoading] = useState(false);
  const [payingOrderId, setPayingOrderId] = useState<string | null>(null);

  const handlePayWithVnPay = async (orderId: string) => {
    setPayingOrderId(orderId);
    try {
      const payRes = await paymentService.createPayment(orderId, 'VNPAY');
      const paymentUrl = payRes.data?.payment_url;
      if (paymentUrl) {
        window.location.href = paymentUrl;
        return;
      }
      toast.error('Không lấy được đường dẫn thanh toán VNPay.');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể khởi tạo thanh toán VNPay.');
    } finally {
      setPayingOrderId(null);
    }
  };

  const fetchMyOrders = useCallback(() => {
    if (!user?.id) return;
    setLoading(true);
    orderService
      .getByUser(user.id, { page: 0, limit: 20 })
      .then((res) => setOrders((res.data || []).map(mapOrderToClient)))
      .catch(() => setOrders([]))
      .finally(() => setLoading(false));
  }, [user?.id]);

  useEffect(() => {
    fetchMyOrders();
  }, [fetchMyOrders]);

  useEffect(() => {
    const onFocus = () => fetchMyOrders();
    window.addEventListener('focus', onFocus);
    return () => window.removeEventListener('focus', onFocus);
  }, [fetchMyOrders]);

  const formatOrderDate = (val: unknown) => {
    if (Array.isArray(val) && val.length >= 3) {
      return `${String(val[2]).padStart(2, '0')}/${String(val[1]).padStart(2, '0')}/${val[0]}`;
    }
    if (typeof val === 'string' && val.includes('-')) {
      const [y, m, d] = val.split('T')[0].split('-');
      if (y && m && d) return `${d}/${m}/${y}`;
    }
    return String(val || '');
  };

  const getStatusMeta = (status: ClientOrder['status']) => {
    switch (status) {
      case 'pending':
        return {
          badgeClass: 'bg-amber-50 text-amber-700',
          label: 'Chờ người bán xác nhận',
          trackText: 'Đơn hàng đang chờ người bán xác nhận',
          icon: <Clock className="h-3.5 w-3.5" />,
        };
      case 'processing':
        return {
          badgeClass: 'bg-indigo-50 text-indigo-700',
          label: 'Đã xác nhận / Đang chuẩn bị hàng',
          trackText: 'Shop đã xác nhận và đang đóng gói đơn hàng',
          icon: <Package className="h-3.5 w-3.5" />,
        };
      case 'shipping':
        return {
          badgeClass: 'bg-blue-50 text-blue-700',
          label: 'Đang giao hàng',
          trackText: 'Đơn hàng đang trên đường giao tới bạn',
          icon: <Truck className="h-3.5 w-3.5" />,
        };
      case 'completed':
        return {
          badgeClass: 'bg-emerald-50 text-emerald-700',
          label: 'Giao hàng thành công',
          trackText: 'Đơn hàng đã được giao thành công',
          icon: <CheckCircle className="h-3.5 w-3.5" />,
        };
      case 'cancelled':
        return {
          badgeClass: 'bg-rose-50 text-rose-700',
          label: 'Đã hủy',
          trackText: 'Đơn hàng đã bị hủy',
          icon: <RotateCcw className="h-3.5 w-3.5" />,
        };
    }
  };

  const filteredOrders = orders.filter((o) => {
    if (activeTab === 'shipping' && o.status !== 'shipping') return false;
    if (activeTab === 'processing' && o.status !== 'processing') return false;
    if (activeTab === 'pending' && o.status !== 'pending') return false;
    if (activeTab === 'completed' && o.status !== 'completed') return false;
    if (activeTab === 'cancelled' && o.status !== 'cancelled') return false;
    return true;
  });

  return (
    <div className="max-w-5xl mx-auto px-6 py-10 space-y-8">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">Lịch sử đơn hàng của tôi</h1>
          <p className="text-xs text-slate-500 mt-1">Theo dõi quá trình vận chuyển và lịch sử mua sắm</p>
        </div>
        <button
          type="button"
          onClick={fetchMyOrders}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 transition"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          <span>Làm mới</span>
        </button>
      </div>

      {/* Tabs */}
      <div className="flex flex-wrap gap-6 border-b border-slate-200 text-xs font-bold">
        {[
          { key: 'all', label: `Tất cả đơn (${orders.length})` },
          { key: 'pending', label: `Chờ xác nhận (${orders.filter((o) => o.status === 'pending').length})` },
          { key: 'processing', label: `Đang xử lý (${orders.filter((o) => o.status === 'processing').length})` },
          { key: 'shipping', label: `Đang vận chuyển (${orders.filter((o) => o.status === 'shipping').length})` },
          { key: 'completed', label: `Đã hoàn tất (${orders.filter((o) => o.status === 'completed').length})` },
          { key: 'cancelled', label: `Đã hủy (${orders.filter((o) => o.status === 'cancelled').length})` },
        ].map((tab) => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key)}
            className={`pb-3 transition ${
              activeTab === tab.key
                ? 'border-b-2 border-blue-600 text-blue-600'
                : 'text-slate-500 hover:text-slate-900'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* List */}
      <div className="space-y-4">
        {loading ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">
            Đang tải đơn hàng...
          </div>
        ) : filteredOrders.length === 0 ? (
          <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-400">
            Không có đơn hàng nào trong mục này.
          </div>
        ) : (
          filteredOrders.map((o) => {
            const meta = getStatusMeta(o.status);

            return (
              <div key={o.id} className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3 text-xs">
                  <div>
                    <span className="font-bold text-slate-900">Mã đơn: #{o.orderCode}</span>
                    <span className="text-slate-400 ml-3">Đặt ngày: {formatOrderDate(o.createdAt)}</span>
                  </div>
                  <span className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 font-bold ${meta.badgeClass}`}>
                    {meta.icon}
                    <span>{meta.label}</span>
                  </span>
                </div>

                <div className="flex items-center justify-between text-xs py-2">
                  <div>
                    <p className="font-semibold text-slate-900">{o.itemsSummary}</p>
                    <p className="text-[11px] text-slate-400 mt-1">
                      Phương thức: {o.paymentMethod} •{' '}
                      <span
                        className={
                          o.paymentStatus === 'PAID'
                            ? 'font-bold text-emerald-600'
                            : 'font-semibold text-amber-600'
                        }
                      >
                        {o.paymentStatus === 'PAID' ? 'Đã thanh toán' : 'Chưa thanh toán'}
                      </span>
                    </p>
                    <p className="text-[11px] text-slate-500 mt-0.5">Địa chỉ: {o.shippingAddress}</p>
                  </div>
                  <div className="text-right">
                    <p className="text-xs text-slate-500">Tổng thanh toán:</p>
                    <p className="text-base font-black text-slate-900 mt-0.5">
                      {o.totalAmount.toLocaleString('vi-VN')}đ
                    </p>
                  </div>
                </div>

                <div className="flex justify-end gap-3 border-t border-slate-100 pt-3 text-xs">
                  {o.status !== 'cancelled' && o.paymentStatus !== 'PAID' && (
                    <button
                      onClick={() => handlePayWithVnPay(o.id)}
                      disabled={payingOrderId === o.id}
                      className="rounded-xl bg-blue-600 px-4 py-2 font-bold text-white hover:bg-blue-700 transition disabled:opacity-60"
                    >
                      {payingOrderId === o.id ? 'Đang chuyển VNPay...' : 'Thanh toán VNPay'}
                    </button>
                  )}
                  <button
                    onClick={() => toast.info(`Đơn #${o.orderCode}: ${meta.trackText}`)}
                    className="rounded-xl border border-slate-200 px-4 py-2 font-bold text-slate-700 hover:bg-slate-50"
                  >
                    Theo dõi đơn
                  </button>
                  <Link
                    to="/products"
                    className="rounded-xl bg-slate-900 px-4 py-2 font-bold text-white hover:bg-blue-600 transition"
                  >
                    Mua lại
                  </Link>
                </div>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
};

