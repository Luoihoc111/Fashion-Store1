import React, { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Trash2,
  ArrowRight,
  ShieldCheck,
  Ticket,
  ChevronRight,
  X,
  CheckCircle2,
  Sparkles,
} from 'lucide-react';
import { useCart, useUser } from '@/context';
import { couponService, CouponItemApi } from '@/services';
import { formatCurrency, formatDateOnly, isImageUrl } from '@/lib/utils';
import { toast } from '@/store';

export const CartPage: React.FC = () => {
  const { items, updateQuantity, removeItem, subTotal } = useCart();
  const { user } = useUser();
  const navigate = useNavigate();

  const [validCoupons, setValidCoupons] = useState<CouponItemApi[]>([]);
  const [invalidCoupons, setInvalidCoupons] = useState<CouponItemApi[]>([]);
  const [loadingCoupons, setLoadingCoupons] = useState(false);
  const [isVoucherModalOpen, setIsVoucherModalOpen] = useState(false);

  const [appliedCouponCode, setAppliedCouponCode] = useState<string | null>(null);
  const [discount, setDiscount] = useState(0);

  const shippingFee = subTotal >= 499000 ? 0 : 30000;

  const buildCartPayload = useCallback(
    () =>
      items.map((it) => ({
        product_id: Number(it.productId),
        size_id: it.sizeId,
        quantity: it.quantity,
      })),
    [items]
  );

  const clearVoucher = useCallback(() => {
    setAppliedCouponCode(null);
    setDiscount(0);
  }, []);

  const applyCoupon = useCallback(
    async (code: string, silent = false) => {
      if (!user || items.length === 0) return;
      try {
        const calcRes = await couponService.calculateValue({
          coupon_codes: [code],
          items: buildCartPayload(),
        });
        const totalDiscount =
          (calcRes.data?.product_discount || 0) + (calcRes.data?.global_discount || 0);
        if (totalDiscount <= 0) {
          clearVoucher();
          if (!silent) {
            toast.warning('Voucher không hợp lệ hoặc chưa đủ điều kiện áp dụng.');
          }
          return;
        }
        setAppliedCouponCode(code);
        setDiscount(totalDiscount);
        setIsVoucherModalOpen(false);
        if (!silent) {
          toast.success(`Đã chọn voucher ${code} (-${formatCurrency(totalDiscount)})`);
        }
      } catch (err: any) {
        clearVoucher();
        if (!silent) {
          toast.error(err?.response?.data?.message || 'Không thể áp dụng voucher này.');
        }
      }
    },
    [user, items.length, buildCartPayload, clearVoucher]
  );

  useEffect(() => {
    if (!user || items.length === 0) {
      setValidCoupons([]);
      setInvalidCoupons([]);
      clearVoucher();
      return;
    }

    let cancelled = false;
    setLoadingCoupons(true);
    couponService
      .getAvailable(buildCartPayload())
      .then((res) => {
        if (cancelled) return;
        const valid = res.data?.valid || [];
        const invalid = res.data?.invalid || [];
        setValidCoupons(valid);
        setInvalidCoupons(invalid);

        if (appliedCouponCode) {
          const stillValid = valid.some((v) => v.code === appliedCouponCode);
          if (stillValid) {
            applyCoupon(appliedCouponCode, true);
          } else {
            clearVoucher();
          }
        }
      })
      .catch(() => {
        if (!cancelled) {
          setValidCoupons([]);
          setInvalidCoupons([]);
        }
      })
      .finally(() => {
        if (!cancelled) setLoadingCoupons(false);
      });

    return () => {
      cancelled = true;
    };
  }, [user, items, buildCartPayload, appliedCouponCode, applyCoupon, clearVoucher]);

  const handleOpenVoucherModal = () => {
    if (!user) {
      toast.warning('Vui lòng đăng nhập để chọn voucher của bạn.');
      navigate('/login');
      return;
    }
    setIsVoucherModalOpen(true);
  };

  const finalTotal = Math.max(0, subTotal - discount) + shippingFee;

  if (items.length === 0) {
    return (
      <div className="max-w-4xl mx-auto px-6 py-20 text-center space-y-4">
        <div className="flex h-20 w-20 mx-auto items-center justify-center rounded-full bg-slate-100 text-slate-400 text-4xl">
          🛍️
        </div>
        <h2 className="text-2xl font-bold text-slate-900">Giỏ hàng của bạn đang trống</h2>
        <p className="text-xs text-slate-500 max-w-sm mx-auto">
          Hãy khám phá bộ sưu tập Thu Đông mới nhất để chọn cho mình những món đồ ưng ý nhé!
        </p>
        <div className="pt-2">
          <Link
            to="/products"
            className="inline-flex items-center gap-2 rounded-full bg-slate-900 px-8 py-3 text-xs font-bold text-white hover:bg-blue-600 transition"
          >
            <span>Tiếp tục mua sắm</span>
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto px-6 py-10">
      <h1 className="text-2xl font-extrabold text-slate-900 mb-8">
        Giỏ hàng của bạn ({items.reduce((s, it) => s + it.quantity, 0)} món)
      </h1>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-10">
        {/* Left: Items list (2 cols) */}
        <div className="lg:col-span-2 space-y-4">
          <div className="rounded-2xl border border-slate-200 bg-white shadow-sm divide-y divide-slate-100 overflow-hidden">
            {items.map((it) => (
              <div key={it.id} className="p-5 flex items-center justify-between gap-4">
                <div className="flex items-center gap-4">
                  <div className="h-16 w-16 rounded-xl bg-slate-100 flex items-center justify-center text-3xl shadow-inner border border-slate-200 overflow-hidden shrink-0">
                    {isImageUrl(it.thumbnail) ? (
                      <img src={it.thumbnail} alt={it.name} className="h-full w-full object-cover" />
                    ) : (
                      <span>{it.thumbnail}</span>
                    )}
                  </div>
                  <div>
                    <h3 className="font-bold text-sm text-slate-900">{it.name}</h3>
                    <p className="text-xs text-slate-400 mt-0.5">
                      Size: <strong className="text-slate-700">{it.size || 'L'}</strong>
                      {it.color && <> • Màu: <strong className="text-slate-700">{it.color}</strong></>}
                    </p>
                    <p className="font-bold text-xs text-blue-600 mt-1">
                      {it.price.toLocaleString('vi-VN')}đ
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-6">
                  {/* Quantity */}
                  <div className="flex items-center rounded-lg border border-slate-200 overflow-hidden bg-slate-50">
                    <button
                      onClick={() => updateQuantity(it.id, it.quantity - 1)}
                      className="px-2.5 py-1 text-xs text-slate-600 hover:bg-slate-200 font-bold"
                    >
                      -
                    </button>
                    <span className="px-3 py-1 text-xs font-bold text-slate-900">
                      {it.quantity}
                    </span>
                    <button
                      onClick={() => updateQuantity(it.id, it.quantity + 1)}
                      className="px-2.5 py-1 text-xs text-slate-600 hover:bg-slate-200 font-bold"
                    >
                      +
                    </button>
                  </div>

                  {/* Line Total */}
                  <span className="font-black text-sm text-slate-900 min-w-[100px] text-right">
                    {(it.price * it.quantity).toLocaleString('vi-VN')}đ
                  </span>

                  {/* Remove */}
                  <button
                    onClick={() => removeItem(it.id)}
                    className="text-slate-400 hover:text-rose-600 p-1 rounded transition"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="flex justify-between items-center text-xs text-slate-500 pt-2">
            <Link to="/products" className="font-semibold text-blue-600 hover:underline">
              ← Tiếp tục chọn thêm sản phẩm
            </Link>
            <span>Freeship cho mọi đơn hàng từ 499K</span>
          </div>
        </div>

        {/* Right: Summary & Checkout (1 col) */}
        <div className="space-y-6">
          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-6">
            <h3 className="font-bold text-base text-slate-900">Tóm tắt đơn hàng</h3>

            {/* Voucher Selector */}
            <div className="space-y-2">
              <button
                type="button"
                onClick={handleOpenVoucherModal}
                className="w-full flex items-center justify-between rounded-xl border border-dashed border-blue-300 bg-blue-50/50 px-3.5 py-3 text-xs hover:bg-blue-50 hover:border-blue-500 transition"
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <Ticket className="h-4 w-4 text-blue-600 shrink-0" />
                  <div className="text-left min-w-0">
                    {appliedCouponCode ? (
                      <>
                        <p className="font-bold text-blue-700 truncate">
                          Voucher: {appliedCouponCode}
                        </p>
                        <p className="text-[11px] text-emerald-600 font-semibold">
                          Đang giảm {formatCurrency(discount)}
                        </p>
                      </>
                    ) : (
                      <>
                        <p className="font-bold text-slate-800">Chọn voucher giảm giá</p>
                        <p className="text-[11px] text-slate-500">
                          {!user
                            ? 'Đăng nhập để xem voucher của bạn'
                            : loadingCoupons
                            ? 'Đang kiểm tra voucher...'
                            : validCoupons.length > 0
                            ? `${validCoupons.length} voucher khả dụng cho đơn này`
                            : 'Chưa có voucher áp dụng cho đơn này'}
                        </p>
                      </>
                    )}
                  </div>
                </div>
                <span className="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-3 py-1.5 text-[11px] font-bold text-white shrink-0">
                  <span>{appliedCouponCode ? 'Đổi' : 'Chọn voucher'}</span>
                  <ChevronRight className="h-3 w-3" />
                </span>
              </button>

              {appliedCouponCode && (
                <div className="px-3 py-2 rounded-lg bg-emerald-50 text-emerald-700 text-xs font-semibold flex items-center justify-between">
                  <span>
                    Đã chọn <strong>{appliedCouponCode}</strong> (-{formatCurrency(discount)})
                  </span>
                  <button
                    type="button"
                    onClick={clearVoucher}
                    className="text-rose-600 hover:underline text-[11px] font-bold"
                  >
                    Bỏ chọn
                  </button>
                </div>
              )}
            </div>

            {/* Price breakdown */}
            <div className="space-y-3 text-xs border-t border-slate-100 pt-4">
              <div className="flex justify-between text-slate-600">
                <span>Tạm tính</span>
                <span className="font-semibold">{subTotal.toLocaleString('vi-VN')}đ</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Phí vận chuyển</span>
                <span className="font-semibold">
                  {shippingFee === 0 ? <span className="text-emerald-600 font-bold">MIỄN PHÍ</span> : `${shippingFee.toLocaleString('vi-VN')}đ`}
                </span>
              </div>
              {discount > 0 && (
                <div className="flex justify-between text-emerald-600 font-semibold">
                  <span>Giảm giá voucher</span>
                  <span>-{discount.toLocaleString('vi-VN')}đ</span>
                </div>
              )}
              <div className="flex justify-between items-center text-sm font-black text-slate-900 border-t border-slate-100 pt-4">
                <span>Tổng cộng</span>
                <span className="text-lg text-blue-600">{finalTotal.toLocaleString('vi-VN')}đ</span>
              </div>
            </div>

            {/* Checkout Button */}
            <button
              onClick={() =>
                navigate('/checkout', {
                  state: appliedCouponCode ? { couponCode: appliedCouponCode } : undefined,
                })
              }
              className="w-full rounded-xl bg-blue-600 py-3.5 text-xs font-extrabold text-white shadow-xl hover:bg-blue-700 transition"
            >
              TIẾN HÀNH ĐẶT HÀNG
            </button>
          </div>

          <div className="rounded-xl bg-slate-50 p-4 border border-slate-200 text-xs text-slate-500 flex items-center gap-3">
            <ShieldCheck className="h-6 w-6 text-emerald-500 shrink-0" />
            <span>Thanh toán an toàn, bảo mật thông tin với chuẩn mã hóa SSL 256-bit.</span>
          </div>
        </div>
      </div>

      {/* Voucher Selection Modal */}
      {isVoucherModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white shadow-2xl border border-slate-200 overflow-hidden">
            <div className="flex items-center justify-between border-b border-slate-100 px-6 py-4">
              <div className="flex items-center gap-2">
                <Ticket className="h-5 w-5 text-blue-600" />
                <div>
                  <h3 className="font-bold text-base text-slate-900">Chọn Voucher của bạn</h3>
                  <p className="text-[11px] text-slate-500">
                    Chọn 1 phiếu giảm giá phù hợp với giỏ hàng hiện tại
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsVoucherModalOpen(false)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="max-h-[65vh] overflow-y-auto p-6 space-y-5">
              {loadingCoupons ? (
                <p className="text-center text-xs text-slate-500 py-8">
                  Đang tải danh sách voucher...
                </p>
              ) : (
                <>
                  <div className="space-y-2.5">
                    <h4 className="text-xs font-bold uppercase text-emerald-700">
                      Voucher có thể áp dụng ({validCoupons.length})
                    </h4>
                    {validCoupons.length === 0 ? (
                      <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 p-4 text-center text-xs text-slate-500">
                        Chưa có voucher nào đủ điều kiện áp dụng cho giỏ hàng này.
                      </div>
                    ) : (
                      validCoupons.map((vc) => {
                        const isSelected = appliedCouponCode === vc.code;
                        const discountLabel = vc.is_percent
                          ? `Giảm ${vc.discount_amount}%${
                              vc.max_discount_amount && vc.max_discount_amount > 0
                                ? ` (tối đa ${formatCurrency(vc.max_discount_amount)})`
                                : ''
                            }`
                          : `Giảm ${formatCurrency(vc.discount_amount)}`;

                        return (
                          <button
                            key={vc.id}
                            type="button"
                            onClick={() =>
                              isSelected
                                ? (clearVoucher(), setIsVoucherModalOpen(false))
                                : applyCoupon(vc.code)
                            }
                            className={`w-full text-left rounded-xl border p-3.5 transition flex items-start justify-between gap-3 ${
                              isSelected
                                ? 'border-blue-600 bg-blue-50/80 ring-2 ring-blue-600/20'
                                : 'border-slate-200 hover:border-blue-400 hover:bg-slate-50/50'
                            }`}
                          >
                            <div className="space-y-1 min-w-0">
                              <div className="flex flex-wrap items-center gap-2">
                                <span className="font-mono text-xs font-bold text-blue-700 bg-white px-2 py-0.5 rounded border border-blue-200">
                                  {vc.code}
                                </span>
                                {vc.assigned_to_user && (
                                  <span className="inline-flex items-center gap-1 rounded-full bg-purple-100 px-2 py-0.5 text-[10px] font-bold text-purple-700">
                                    <Sparkles className="h-2.5 w-2.5" />
                                    Dành riêng cho bạn
                                  </span>
                                )}
                              </div>
                              <p className="text-xs font-bold text-slate-900">{vc.name}</p>
                              <p className="text-[11px] font-semibold text-emerald-600">
                                {discountLabel} • {vc.applicableScope}
                              </p>
                              <p className="text-[11px] text-slate-500">
                                {vc.expires_at
                                  ? `HSD: ${formatDateOnly(vc.expires_at)}`
                                  : 'Không giới hạn thời hạn'}
                                {vc.applyToAll && vc.min_order_value && vc.min_order_value > 0
                                  ? ` • Đơn từ ${formatCurrency(vc.min_order_value)}`
                                  : ''}
                              </p>
                            </div>
                            <div className="shrink-0 pt-1">
                              {isSelected ? (
                                <CheckCircle2 className="h-5 w-5 text-blue-600" />
                              ) : (
                                <span className="rounded-lg border border-blue-600 px-2.5 py-1 text-[11px] font-bold text-blue-600">
                                  Chọn
                                </span>
                              )}
                            </div>
                          </button>
                        );
                      })
                    )}
                  </div>

                  {invalidCoupons.length > 0 && (
                    <div className="space-y-2 pt-2 border-t border-slate-100">
                      <h4 className="text-xs font-bold uppercase text-slate-400">
                        Chưa đủ điều kiện ({invalidCoupons.length})
                      </h4>
                      {invalidCoupons.map((vc) => (
                        <div
                          key={vc.id}
                          className="rounded-xl border border-slate-200 bg-slate-50/80 p-3 opacity-70 space-y-1"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="font-mono text-xs font-bold text-slate-600">
                              {vc.code}
                            </span>
                            <span className="text-[11px] font-semibold text-slate-500">
                              {vc.is_percent
                                ? `Giảm ${vc.discount_amount}%`
                                : `Giảm ${formatCurrency(vc.discount_amount)}`}
                            </span>
                          </div>
                          <p className="text-[11px] text-slate-600">{vc.name}</p>
                          {vc.reason && (
                            <p className="text-[11px] text-rose-600 font-medium">{vc.reason}</p>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                </>
              )}
            </div>

            <div className="flex items-center justify-between border-t border-slate-100 bg-slate-50 px-6 py-3">
              {appliedCouponCode ? (
                <button
                  type="button"
                  onClick={() => {
                    clearVoucher();
                    setIsVoucherModalOpen(false);
                  }}
                  className="text-xs font-bold text-rose-600 hover:underline"
                >
                  Bỏ chọn voucher
                </button>
              ) : (
                <span />
              )}
              <button
                type="button"
                onClick={() => setIsVoucherModalOpen(false)}
                className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-bold text-white hover:bg-slate-800"
              >
                Đóng
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

