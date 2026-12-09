import React from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2, XCircle, ArrowRight, ShoppingBag } from 'lucide-react';

export const VnPayReturnPage: React.FC = () => {
  const [searchParams] = useSearchParams();

  const orderId = searchParams.get('orderId');
  const transactionId = searchParams.get('transactionId');
  const status = searchParams.get('status') || '';
  const paymentStatus = searchParams.get('paymentStatus') || '';
  const responseCode = searchParams.get('responseCode') || '';

  const isSuccess = status === 'SUCCESS' || (responseCode === '00' && paymentStatus === 'PAID');

  return (
    <div className="max-w-xl mx-auto px-6 py-16">
      <div className="rounded-3xl border border-slate-200 bg-white p-8 shadow-xl text-center space-y-5">
        {isSuccess ? (
          <div className="flex h-16 w-16 mx-auto items-center justify-center rounded-full bg-emerald-100 text-emerald-600">
            <CheckCircle2 className="h-10 w-10" />
          </div>
        ) : (
          <div className="flex h-16 w-16 mx-auto items-center justify-center rounded-full bg-rose-100 text-rose-600">
            <XCircle className="h-10 w-10" />
          </div>
        )}

        <div className="space-y-1.5">
          <h1 className="text-2xl font-black text-slate-900">
            {isSuccess ? 'Thanh toán VNPay thành công!' : 'Thanh toán chưa hoàn tất'}
          </h1>
          <p className="text-xs text-slate-500">
            {isSuccess
              ? 'Giao dịch của bạn đã được xác nhận. Cảm ơn bạn đã mua sắm tại FashionStore.'
              : 'Giao dịch đã bị hủy hoặc xảy ra lỗi trong quá trình thanh toán qua VNPay.'}
          </p>
        </div>

        <div className="rounded-2xl bg-slate-50 border border-slate-200 p-4 text-left text-xs space-y-2">
          {orderId && (
            <div className="flex justify-between">
              <span className="text-slate-500">Mã đơn hàng:</span>
              <span className="font-bold text-slate-900">#DH-{orderId}</span>
            </div>
          )}
          {transactionId && (
            <div className="flex justify-between">
              <span className="text-slate-500">Mã giao dịch:</span>
              <span className="font-mono font-semibold text-slate-800">{transactionId}</span>
            </div>
          )}
          {responseCode && (
            <div className="flex justify-between">
              <span className="text-slate-500">Mã phản hồi VNPay:</span>
              <span className="font-bold text-slate-800">{responseCode}</span>
            </div>
          )}
          <div className="flex justify-between">
            <span className="text-slate-500">Trạng thái thanh toán:</span>
            <span className={`font-bold ${isSuccess ? 'text-emerald-600' : 'text-rose-600'}`}>
              {isSuccess ? 'Đã thanh toán' : 'Chưa thanh toán'}
            </span>
          </div>
        </div>

        <div className="flex flex-col sm:flex-row gap-3 pt-2">
          <Link
            to="/orders"
            className="flex-1 inline-flex items-center justify-center gap-2 rounded-xl bg-slate-900 py-3 text-xs font-bold text-white hover:bg-blue-600 transition"
          >
            <ShoppingBag className="h-4 w-4" />
            <span>Xem lịch sử đơn hàng</span>
          </Link>
          <Link
            to="/"
            className="flex-1 inline-flex items-center justify-center gap-2 rounded-xl border border-slate-200 py-3 text-xs font-bold text-slate-700 hover:bg-slate-50 transition"
          >
            <span>Về trang chủ</span>
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </div>
    </div>
  );
};

