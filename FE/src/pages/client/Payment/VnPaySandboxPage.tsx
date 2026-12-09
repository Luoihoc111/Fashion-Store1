import React, { useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CreditCard, CheckCircle2, XCircle, Landmark, QrCode } from 'lucide-react';
import { formatCurrency } from '@/lib/utils';

const SANDBOX_BANKS = [
  { code: 'NCB', name: 'Ngân hàng NCB (Thẻ nội địa test)' },
  { code: 'VIETCOMBANK', name: 'Vietcombank' },
  { code: 'TECHCOMBANK', name: 'Techcombank' },
  { code: 'MBBANK', name: 'MB Bank' },
];

export const VnPaySandboxPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const txnRef = searchParams.get('txnRef') || '';
  const orderId = searchParams.get('orderId') || '';
  const amount = Number(searchParams.get('amount') || 0);
  const orderInfo = searchParams.get('orderInfo') || `Thanh toan don hang #${orderId}`;

  const [selectedBank, setSelectedBank] = useState('NCB');
  const [processing, setProcessing] = useState(false);
  const [qrFailed, setQrFailed] = useState(false);

  const qrPayload = useMemo(() => {
    const origin = typeof window !== 'undefined' ? window.location.origin : 'http://localhost:3000';
    return `${origin}/api/v1/payment/public/vnpay/simulate?txnRef=${encodeURIComponent(
      txnRef
    )}&responseCode=00&bankCode=${encodeURIComponent(selectedBank)}`;
  }, [txnRef, selectedBank]);

  const qrImageUrl = `https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=${encodeURIComponent(
    qrPayload
  )}`;

  const handleSimulate = (responseCode: '00' | '24') => {
    if (!txnRef || processing) return;
    setProcessing(true);
    const params = new URLSearchParams({
      txnRef,
      responseCode,
      bankCode: selectedBank,
    });
    window.location.href = `/api/v1/payment/public/vnpay/simulate?${params.toString()}`;
  };

  return (
    <div className="max-w-lg mx-auto px-6 py-10">
      <div className="rounded-3xl border border-slate-200 bg-white shadow-xl overflow-hidden">
        {/* VNPay Sandbox Header */}
        <div className="bg-gradient-to-r from-[#005baa] to-[#0073d1] px-6 py-5 text-white flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-white/15">
              <CreditCard className="h-5 w-5" />
            </div>
            <div>
              <h1 className="text-base font-extrabold tracking-tight">CỔNG THANH TOÁN VNPAY</h1>
              <p className="text-[11px] text-blue-100">Quét mã VNPAY-QR để thanh toán</p>
            </div>
          </div>
          <span className="rounded-full bg-amber-400 px-2.5 py-0.5 text-[10px] font-black text-slate-900">
            SANDBOX
          </span>
        </div>

        <div className="p-6 space-y-5">
          {/* QR Code Section */}
          <div className="rounded-2xl border border-blue-100 bg-blue-50/40 p-5 flex flex-col items-center text-center space-y-3">
            <div className="flex items-center gap-1.5 text-xs font-bold text-[#005baa]">
              <QrCode className="h-4 w-4" />
              <span>Quét mã QR bằng ứng dụng Ngân hàng / Ví VNPAY</span>
            </div>

            <div className="rounded-2xl bg-white p-3 border border-slate-200 shadow-sm">
              {!qrFailed && txnRef ? (
                <img
                  src={qrImageUrl}
                  alt="VNPay QR Code"
                  className="h-44 w-44 object-contain"
                  onError={() => setQrFailed(true)}
                />
              ) : (
                <div className="h-44 w-44 flex flex-col items-center justify-center bg-slate-50 rounded-xl text-slate-400">
                  <QrCode className="h-16 w-16 text-slate-700" />
                  <span className="text-[10px] font-mono mt-2">{txnRef || 'VNPAY-QR'}</span>
                </div>
              )}
            </div>

            <p className="text-[11px] text-slate-500">
              Số tiền: <strong className="text-[#005baa]">{formatCurrency(amount)}</strong> • Ngân hàng:{' '}
              <strong>{selectedBank}</strong>
            </p>
          </div>

          {/* Order summary */}
          <div className="rounded-2xl bg-slate-50 border border-slate-200 p-4 space-y-2 text-xs">
            <div className="flex justify-between">
              <span className="text-slate-500">Đơn hàng:</span>
              <span className="font-bold text-slate-900">#DH-{orderId}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">Mã giao dịch:</span>
              <span className="font-mono font-semibold text-slate-800">{txnRef || '-'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-500">Nội dung:</span>
              <span className="font-medium text-slate-700">{orderInfo}</span>
            </div>
            <div className="flex justify-between items-baseline border-t border-slate-200 pt-2.5 mt-2">
              <span className="text-slate-600 font-semibold">Số tiền thanh toán:</span>
              <span className="text-xl font-black text-[#005baa]">{formatCurrency(amount)}</span>
            </div>
          </div>

          {/* Bank selector */}
          <div className="space-y-2">
            <label className="flex items-center gap-1.5 text-xs font-bold text-slate-700">
              <Landmark className="h-3.5 w-3.5 text-[#005baa]" />
              <span>Chọn ngân hàng mô phỏng</span>
            </label>
            <select
              value={selectedBank}
              onChange={(e) => setSelectedBank(e.target.value)}
              className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-semibold text-slate-800 focus:border-[#005baa] focus:outline-none"
            >
              {SANDBOX_BANKS.map((b) => (
                <option key={b.code} value={b.code}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>

          {/* Actions */}
          <div className="space-y-2.5 pt-1">
            <button
              type="button"
              disabled={!txnRef || processing}
              onClick={() => handleSimulate('00')}
              className="w-full inline-flex items-center justify-center gap-2 rounded-xl bg-emerald-600 py-3.5 text-xs font-extrabold text-white shadow-lg hover:bg-emerald-700 disabled:opacity-50 transition"
            >
              <CheckCircle2 className="h-4 w-4" />
              <span>
                {processing ? 'Đang xử lý giao dịch...' : 'Xác nhận thanh toán thành công'}
              </span>
            </button>

            <button
              type="button"
              disabled={!txnRef || processing}
              onClick={() => handleSimulate('24')}
              className="w-full inline-flex items-center justify-center gap-2 rounded-xl border border-rose-200 bg-rose-50 py-3 text-xs font-bold text-rose-600 hover:bg-rose-100 disabled:opacity-50 transition"
            >
              <XCircle className="h-4 w-4" />
              <span>Hủy giao dịch / Thanh toán thất bại</span>
            </button>

            <div className="text-center pt-1">
              <Link to="/orders" className="text-xs font-semibold text-slate-500 hover:underline">
                Quay lại Lịch sử đơn hàng
              </Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
