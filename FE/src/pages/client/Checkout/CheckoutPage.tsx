import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import {
  CreditCard,
  CheckCircle,
  MapPin,
  ChevronLeft,
  Tag,
} from 'lucide-react';
import { useCart, useUser } from '@/context';
import { couponService, CouponItemApi, orderService, paymentService } from '@/services';
import { isImageUrl } from '@/lib/utils';
import { toast } from '@/store';

export const CheckoutPage: React.FC = () => {
  const { items, subTotal, clearCart } = useCart();
  const { user } = useUser();
  const navigate = useNavigate();
  const location = useLocation();
  const initialCouponAppliedRef = useRef(false);

  const [formData, setFormData] = useState({
    fullName: user?.fullName || '',
    phone: user?.phoneNumber || '',
    email: user?.email || 'customer@fashionstore.vn',
    city: 'Hồ Chí Minh',
    district: 'Quận 1',
    address: user?.address || '123 Nguyễn Huệ, Phường Bến Nghé',
    notes: 'Giao hàng giờ hành chính',
  });

  useEffect(() => {
    if (user) {
      setFormData((prev) => ({
        ...prev,
        fullName: prev.fullName || user.fullName || '',
        phone: prev.phone || user.phoneNumber || '',
        email: prev.email || user.email || 'customer@fashionstore.vn',
        address: prev.address || user.address || '',
      }));
    }
  }, [user]);

  const [paymentMethod, setPaymentMethod] = useState<'cod' | 'vnpay'>('cod');
  const [isSuccessModal, setIsSuccessModal] = useState(false);
  const [createdOrderId, setCreatedOrderId] = useState<number | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  // Coupon state
  const [validCoupons, setValidCoupons] = useState<CouponItemApi[]>([]);
  const [invalidCoupons, setInvalidCoupons] = useState<CouponItemApi[]>([]);
  const [couponInput, setCouponInput] = useState('');
  const [appliedCouponCode, setAppliedCouponCode] = useState<string | null>(null);
  const [couponDiscount, setCouponDiscount] = useState(0);

  const shippingFee = subTotal >= 499000 ? 0 : 30000;
  const finalTotal = Math.max(0, subTotal - couponDiscount) + shippingFee;

  useEffect(() => {
    if (!user || items.length === 0) {
      setValidCoupons([]);
      setInvalidCoupons([]);
      return;
    }
    const payloadItems = items.map((i) => ({
      product_id: Number(i.productId),
      size_id: i.sizeId,
      quantity: i.quantity,
    }));
    couponService
      .getAvailable(payloadItems)
      .then((res) => {
        setValidCoupons(res.data?.valid || []);
        setInvalidCoupons(res.data?.invalid || []);
      })
      .catch(() => {
        setValidCoupons([]);
        setInvalidCoupons([]);
      });
  }, [user, items]);

  const applyCouponCode = useCallback(
    async (rawCode: string, silent = false) => {
      const code = rawCode.trim().toUpperCase();
      if (!code) return;
      if (!user) {
        if (!silent) toast.warning('Vui lòng đăng nhập để áp dụng mã giảm giá!');
        return;
      }
      try {
        const calcRes = await couponService.calculateValue({
          coupon_codes: [code],
          items: items.map((i) => ({
            product_id: Number(i.productId),
            size_id: i.sizeId,
            quantity: i.quantity,
          })),
        });
        const totalDiscount =
          (calcRes.data?.product_discount || 0) + (calcRes.data?.global_discount || 0);
        if (totalDiscount <= 0) {
          if (!silent) {
            toast.warning('Mã giảm giá không hợp lệ, đã hết hạn hoặc chưa đủ điều kiện áp dụng.');
          }
          return;
        }
        setAppliedCouponCode(code);
        setCouponInput(code);
        setCouponDiscount(totalDiscount);
        if (!silent) {
          toast.success(`Áp dụng mã ${code} giảm ${totalDiscount.toLocaleString('vi-VN')}đ!`);
        }
      } catch (err: any) {
        if (!silent) {
          toast.error(err?.response?.data?.message || 'Không thể áp dụng mã giảm giá này.');
        }
      }
    },
    [user, items]
  );

  useEffect(() => {
    const preselectedCode = (location.state as { couponCode?: string } | null)?.couponCode;
    if (preselectedCode && user && items.length > 0 && !initialCouponAppliedRef.current) {
      initialCouponAppliedRef.current = true;
      applyCouponCode(preselectedCode, true);
    }
  }, [location.state, user, items.length, applyCouponCode]);

  const clearAppliedCoupon = () => {
    setAppliedCouponCode(null);
    setCouponInput('');
    setCouponDiscount(0);
  };

  const handlePlaceOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) {
      toast.warning('Vui lòng đăng nhập trước khi đặt hàng!');
      navigate('/login');
      return;
    }
    if (items.length === 0) {
      toast.warning('Giỏ hàng của bạn đang trống!');
      return;
    }

    setIsSubmitting(true);
    try {
      const paymentMethodId = paymentMethod === 'cod' ? 1 : 3;
      const res = await orderService.create({
        user_id: Number(user.id),
        fullname: formData.fullName.trim(),
        email: formData.email.trim(),
        phone_number: formData.phone.replace(/\s+/g, ''),
        address: `${formData.address}, ${formData.district}, ${formData.city}`,
        note: formData.notes,
        total_money: finalTotal,
        payment_method_id: paymentMethodId,
        coupon_codes: appliedCouponCode ? [appliedCouponCode] : undefined,
        items: items.map((i) => ({
          product_id: Number(i.productId),
          size_id: i.sizeId,
          quantity: i.quantity,
        })),
      });

      const orderId = res.data?.id;
      if (paymentMethod === 'vnpay' && orderId) {
        const payRes = await paymentService.createPayment(orderId, 'VNPAY');
        const paymentUrl = payRes.data?.payment_url;
        if (paymentUrl) {
          clearCart();
          window.location.href = paymentUrl;
          return;
        }
        toast.error('Đơn hàng đã tạo nhưng không nhận được liên kết thanh toán VNPay.');
        navigate('/orders');
        return;
      }

      setCreatedOrderId(orderId ?? null);
      setIsSuccessModal(true);
      clearCart();
      toast.success(res.message || 'Đặt hàng thành công!');
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Đặt hàng thất bại, vui lòng kiểm tra lại thông tin.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-6 py-10">
      <Link to="/cart" className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-blue-600 mb-6">
        <ChevronLeft className="h-4 w-4" />
        <span>Quay lại giỏ hàng</span>
      </Link>

      <h1 className="text-2xl font-extrabold text-slate-900 mb-8">Thanh toán đơn hàng</h1>

      <form onSubmit={handlePlaceOrder} className="grid grid-cols-1 lg:grid-cols-3 gap-10">
        {/* Left: Address & Payment Method (2 cols) */}
        <div className="lg:col-span-2 space-y-8">
          {/* 1. Thông tin giao hàng */}
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <h3 className="font-bold text-base text-slate-900 flex items-center gap-2">
              <MapPin className="h-5 w-5 text-blue-600" />
              <span>1. Thông tin người nhận & Địa chỉ giao hàng</span>
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
              <div>
                <label className="block font-semibold text-slate-700">Họ và tên *</label>
                <input
                  type="text"
                  required
                  value={formData.fullName}
                  onChange={(e) => setFormData({ ...formData, fullName: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700">Số điện thoại nhận hàng *</label>
                <input
                  type="text"
                  required
                  value={formData.phone}
                  onChange={(e) => setFormData({ ...formData, phone: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700">Email nhận thông báo *</label>
                <input
                  type="email"
                  required
                  value={formData.email}
                  onChange={(e) => setFormData({ ...formData, email: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700">Tỉnh / Thành phố *</label>
                <input
                  type="text"
                  required
                  value={formData.city}
                  onChange={(e) => setFormData({ ...formData, city: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700">Quận / Huyện *</label>
                <input
                  type="text"
                  required
                  value={formData.district}
                  onChange={(e) => setFormData({ ...formData, district: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="block font-semibold text-slate-700">Địa chỉ cụ thể (Số nhà, tên đường) *</label>
                <input
                  type="text"
                  required
                  value={formData.address}
                  onChange={(e) => setFormData({ ...formData, address: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>

              <div className="sm:col-span-2">
                <label className="block font-semibold text-slate-700">Ghi chú giao hàng</label>
                <input
                  type="text"
                  value={formData.notes}
                  onChange={(e) => setFormData({ ...formData, notes: e.target.value })}
                  placeholder="Ví dụ: Gọi trước khi giao 15 phút"
                  className="mt-1 w-full rounded-xl border border-slate-200 p-2.5 focus:border-blue-600 focus:outline-none"
                />
              </div>
            </div>
          </div>

          {/* 2. Phương thức thanh toán */}
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <h3 className="font-bold text-base text-slate-900 flex items-center gap-2">
              <CreditCard className="h-5 w-5 text-blue-600" />
              <span>2. Phương thức thanh toán</span>
            </h3>

            <div className="space-y-3 text-xs">
              {[
                {
                  id: 'cod',
                  label: 'Thanh toán tiền mặt khi nhận hàng (COD)',
                  desc: 'Kiểm tra hàng trước khi thanh toán cho shipper',
                },
                {
                  id: 'vnpay',
                  label: 'Thanh toán trực tuyến qua VNPay',
                  desc: 'Hỗ trợ quét mã VNPAY-QR, thẻ ATM nội địa, Visa / MasterCard / JCB',
                },
              ].map((m) => (
                <label
                  key={m.id}
                  className={`flex items-start gap-3 p-3.5 rounded-xl border cursor-pointer transition ${
                    paymentMethod === m.id
                      ? 'border-blue-600 bg-blue-50/50 shadow-sm'
                      : 'border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <input
                    type="radio"
                    name="payment"
                    value={m.id}
                    checked={paymentMethod === m.id}
                    onChange={() => setPaymentMethod(m.id as any)}
                    className="mt-0.5"
                  />
                  <div>
                    <p className="font-bold text-slate-900">{m.label}</p>
                    <p className="text-[11px] text-slate-500 mt-0.5">{m.desc}</p>
                  </div>
                </label>
              ))}
            </div>
          </div>
        </div>

        {/* Right: Order Summary (1 col) */}
        <div className="space-y-6">
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4">
            <h3 className="font-bold text-base text-slate-900">Chi tiết đơn hàng</h3>

            {/* List items */}
            <div className="divide-y divide-slate-100 max-h-60 overflow-y-auto pr-1">
              {items.map((it) => (
                <div key={it.id} className="py-3 flex items-center justify-between gap-3 text-xs">
                  <div className="flex items-center gap-3">
                    <div className="h-11 w-11 rounded-lg bg-slate-100 flex items-center justify-center text-xl overflow-hidden shrink-0">
                      {isImageUrl(it.thumbnail) ? (
                        <img src={it.thumbnail} alt={it.name} className="h-full w-full object-cover" />
                      ) : (
                        <span>{it.thumbnail}</span>
                      )}
                    </div>
                    <div>
                      <p className="font-bold text-slate-900 line-clamp-1">{it.name}</p>
                      <p className="text-[11px] text-slate-400">
                        Size: {it.size || 'L'} x {it.quantity}
                      </p>
                    </div>
                  </div>
                  <span className="font-bold text-slate-900">
                    {(it.price * it.quantity).toLocaleString('vi-VN')}đ
                  </span>
                </div>
              ))}
            </div>

            {/* Voucher / Coupon selector */}
            <div className="space-y-2.5 border-t border-slate-100 pt-4">
              <label className="text-xs font-bold text-slate-700 flex items-center gap-1.5">
                <Tag className="h-3.5 w-3.5 text-blue-600" />
                <span>Mã giảm giá / Voucher</span>
              </label>
              <div className="flex gap-2">
                <input
                  type="text"
                  placeholder="Nhập mã giảm giá..."
                  value={couponInput}
                  onChange={(e) => setCouponInput(e.target.value.toUpperCase())}
                  className="flex-1 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 text-xs font-semibold uppercase focus:border-blue-600 focus:bg-white focus:outline-none"
                />
                {appliedCouponCode ? (
                  <button
                    type="button"
                    onClick={clearAppliedCoupon}
                    className="rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-bold text-rose-600 hover:bg-rose-100"
                  >
                    Bỏ mã
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => applyCouponCode(couponInput)}
                    className="rounded-xl bg-slate-900 px-3.5 py-2 text-xs font-bold text-white hover:bg-blue-600 transition"
                  >
                    Áp dụng
                  </button>
                )}
              </div>

              {validCoupons.length > 0 && (
                <div className="space-y-1.5 max-h-36 overflow-y-auto pr-1">
                  <p className="text-[11px] font-semibold text-emerald-700">
                    Phiếu hợp lệ cho đơn này ({validCoupons.length}):
                  </p>
                  {validCoupons.map((vc) => {
                    const selected = appliedCouponCode === vc.code;
                    return (
                      <button
                        type="button"
                        key={vc.id}
                        onClick={() => (selected ? clearAppliedCoupon() : applyCouponCode(vc.code))}
                        className={`w-full text-left rounded-xl border p-2 text-[11px] transition flex items-center justify-between gap-2 ${
                          selected
                            ? 'border-blue-600 bg-blue-50'
                            : 'border-slate-200 hover:border-blue-400'
                        }`}
                      >
                        <div className="min-w-0">
                          <span className="font-mono font-bold text-blue-700">{vc.code}</span>
                          {vc.assigned_to_user && (
                            <span className="ml-1.5 rounded bg-purple-100 px-1.5 py-0.5 text-[9px] font-bold text-purple-700">
                              Riêng bạn
                            </span>
                          )}
                          <p className="text-slate-600 truncate">
                            {vc.name} • {vc.applicableScope}
                          </p>
                        </div>
                        <span className="font-bold text-emerald-600 shrink-0">
                          {vc.is_percent
                            ? `-${vc.discount_amount}%`
                            : `-${vc.discount_amount.toLocaleString('vi-VN')}đ`}
                        </span>
                      </button>
                    );
                  })}
                </div>
              )}

              {invalidCoupons.length > 0 && (
                <p className="text-[10px] text-slate-400">
                  {invalidCoupons.length} phiếu khác chưa đủ điều kiện ({invalidCoupons[0].code}: {invalidCoupons[0].reason})
                </p>
              )}
            </div>

            {/* Summary */}
            <div className="space-y-2.5 text-xs border-t border-slate-100 pt-4">
              <div className="flex justify-between text-slate-600">
                <span>Tạm tính</span>
                <span className="font-semibold">{subTotal.toLocaleString('vi-VN')}đ</span>
              </div>
              {couponDiscount > 0 && (
                <div className="flex justify-between text-emerald-600 font-semibold">
                  <span>Giảm giá ({appliedCouponCode})</span>
                  <span>-{couponDiscount.toLocaleString('vi-VN')}đ</span>
                </div>
              )}
              <div className="flex justify-between text-slate-600">
                <span>Phí vận chuyển</span>
                <span className="font-semibold">
                  {shippingFee === 0 ? <span className="text-emerald-600 font-bold">MIỄN PHÍ</span> : `${shippingFee.toLocaleString('vi-VN')}đ`}
                </span>
              </div>
              <div className="flex justify-between items-center text-sm font-black text-slate-900 border-t border-slate-100 pt-3">
                <span>Tổng thanh toán</span>
                <span className="text-xl text-blue-600">{finalTotal.toLocaleString('vi-VN')}đ</span>
              </div>
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="w-full rounded-xl bg-blue-600 py-3.5 text-xs font-black text-white shadow-xl hover:bg-blue-700 transition disabled:opacity-60"
            >
              {isSubmitting
                ? 'ĐANG XỬ LÝ...'
                : paymentMethod === 'vnpay'
                ? 'THANH TOÁN QUA VNPAY'
                : 'ĐẶT HÀNG NGAY'}
            </button>
          </div>
        </div>
      </form>

      {/* SUCCESS MODAL */}
      {isSuccessModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-3xl bg-white p-8 text-center shadow-2xl space-y-4">
            <div className="flex h-16 w-16 mx-auto items-center justify-center rounded-full bg-emerald-100 text-emerald-600">
              <CheckCircle className="h-10 w-10" />
            </div>
            <h3 className="text-xl font-bold text-slate-900">Đặt hàng thành công!</h3>
            <p className="text-xs text-slate-500 leading-relaxed">
              Cảm ơn bạn đã mua sắm tại FashionStore. Mã đơn hàng của bạn là{' '}
              <strong className="text-blue-600">#DH-{createdOrderId ?? 'MỚI'}</strong>. Chúng tôi sẽ liên hệ sớm để xác nhận giao hàng.
            </p>

            <div className="pt-4 flex gap-3">
              <button
                onClick={() => navigate('/orders')}
                className="flex-1 rounded-xl bg-slate-900 py-3 text-xs font-bold text-white hover:bg-blue-600 transition"
              >
                Xem đơn hàng của tôi
              </button>
              <button
                onClick={() => navigate('/')}
                className="flex-1 rounded-xl border border-slate-200 py-3 text-xs font-bold text-slate-700 hover:bg-slate-50 transition"
              >
                Về trang chủ
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

