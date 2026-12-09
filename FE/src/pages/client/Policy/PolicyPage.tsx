import React from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Truck, RotateCcw, ShieldCheck, Award, ArrowLeft } from 'lucide-react';

type PolicySectionKey = 'shipping' | 'return' | 'privacy' | 'loyalty';

const SECTIONS: {
  key: PolicySectionKey;
  title: string;
  icon: React.FC<{ className?: string }>;
  summary: string;
  bullets: string[];
}[] = [
  {
    key: 'shipping',
    title: 'Chính sách giao nhận',
    icon: Truck,
    summary: 'Giao hàng toàn quốc nhanh chóng, miễn phí vận chuyển với đơn hàng từ 499.000đ.',
    bullets: [
      'Miễn phí vận chuyển cho tất cả đơn hàng có giá trị từ 499.000đ trở lên.',
      'Đơn hàng dưới 499.000đ áp dụng mức phí đồng giá 30.000đ toàn quốc.',
      'Nội thành Hà Nội & TP.HCM: giao dự kiến trong 1 - 2 ngày làm việc.',
      'Các tỉnh thành khác: giao dự kiến trong 3 - 5 ngày làm việc.',
      'Hỗ trợ kiểm tra ngoại quan gói hàng trước khi thanh toán (COD).',
    ],
  },
  {
    key: 'return',
    title: 'Chính sách đổi trả & bảo hành',
    icon: RotateCcw,
    summary: 'Hỗ trợ đổi size và đổi sản phẩm lỗi trong vòng 30 ngày kể từ ngày nhận hàng.',
    bullets: [
      'Đổi size hoặc đổi mẫu miễn phí trong vòng 30 ngày nếu sản phẩm còn nguyên tem mác, chưa qua sử dụng.',
      'Hoàn tiền hoặc đổi mới 100% nếu sản phẩm bị lỗi từ nhà sản xuất hoặc giao sai mẫu/size.',
      'Bảo hành đường may, keo dán giày trong 6 tháng tại toàn bộ hệ thống FashionStore.',
      'Liên hệ hotline 1900 6868 hoặc gửi yêu cầu kèm mã đơn hàng để được hỗ trợ thu hồi tận nơi.',
    ],
  },
  {
    key: 'privacy',
    title: 'Chính sách bảo mật thông tin',
    icon: ShieldCheck,
    summary: 'Cam kết bảo vệ tuyệt đối thông tin cá nhân và lịch sử giao dịch của khách hàng.',
    bullets: [
      'Thông tin họ tên, số điện thoại, địa chỉ chỉ được sử dụng cho mục đích xác nhận và giao đơn hàng.',
      'Thanh toán trực tuyến qua cổng VNPay được mã hóa và bảo mật theo tiêu chuẩn ngân hàng.',
      'FashionStore không chia sẻ, mua bán dữ liệu khách hàng cho bên thứ ba ngoài đơn vị vận chuyển.',
      'Khách hàng có thể cập nhật hoặc yêu cầu chỉnh sửa thông tin cá nhân bất kỳ lúc nào tại trang Tài khoản.',
    ],
  },
  {
    key: 'loyalty',
    title: 'Chương trình Khách hàng thân thiết',
    icon: Award,
    summary: 'Tích điểm từ mọi đơn hàng thành công và nhận voucher ưu đãi độc quyền dành riêng cho bạn.',
    bullets: [
      'Hội viên được cấp các mã giảm giá riêng theo chương trình tri ân và dịp lễ lớn.',
      'Kiểm tra danh sách voucher khả dụng và mã dành riêng cho tài khoản tại mục Tài khoản → Điểm thưởng & Voucher.',
      'Áp dụng voucher trực tiếp tại Giỏ hàng hoặc trang Thanh toán trước khi xác nhận đơn.',
      'Ưu đãi thành viên được cập nhật liên tục theo hạng mức mua sắm.',
    ],
  },
];

export const PolicyPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const rawSection = searchParams.get('section') as PolicySectionKey | null;
  const activeKey: PolicySectionKey =
    SECTIONS.some((s) => s.key === rawSection) && rawSection ? rawSection : 'shipping';

  const activeSection = SECTIONS.find((s) => s.key === activeKey) || SECTIONS[0];
  const ActiveIcon = activeSection.icon;

  return (
    <div className="max-w-5xl mx-auto px-6 py-10 space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">Chính sách & Hỗ trợ FashionStore</h1>
          <p className="text-xs text-slate-500 mt-1">
            Thông tin chi tiết về giao nhận, đổi trả, bảo mật và ưu đãi thành viên
          </p>
        </div>
        <Link
          to="/products"
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50 transition"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          <span>Quay lại mua sắm</span>
        </Link>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {/* Sidebar tabs */}
        <div className="rounded-2xl border border-slate-200 bg-white p-2 shadow-sm space-y-1 h-fit">
          {SECTIONS.map((s) => {
            const Icon = s.icon;
            const isActive = s.key === activeKey;
            return (
              <button
                key={s.key}
                type="button"
                onClick={() => setSearchParams({ section: s.key })}
                className={`flex items-center gap-3 w-full p-3 rounded-xl text-left text-xs font-semibold transition ${
                  isActive ? 'bg-blue-50 text-blue-600 font-bold' : 'text-slate-700 hover:bg-slate-50'
                }`}
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span>{s.title}</span>
              </button>
            );
          })}
        </div>

        {/* Content card */}
        <div className="md:col-span-2 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-5">
          <div className="flex items-start gap-3 border-b border-slate-100 pb-4">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-50 text-blue-600 shrink-0">
              <ActiveIcon className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-lg font-extrabold text-slate-900">{activeSection.title}</h2>
              <p className="text-xs text-slate-500 mt-1">{activeSection.summary}</p>
            </div>
          </div>

          <ul className="space-y-3 text-xs text-slate-700 leading-relaxed">
            {activeSection.bullets.map((line, idx) => (
              <li key={idx} className="flex items-start gap-2.5">
                <span className="mt-1 h-1.5 w-1.5 rounded-full bg-blue-600 shrink-0" />
                <span>{line}</span>
              </li>
            ))}
          </ul>
        </div>
      </div>
    </div>
  );
};

