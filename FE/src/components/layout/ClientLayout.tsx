import React, { useState } from 'react';
import { NavLink, Outlet, Link, useLocation, useNavigate } from 'react-router-dom';
import {
  ShoppingBag,
  User,
  Search,
  ShieldCheck,
  Headphones,
  RotateCcw,
  Truck,
  Zap,
  ChevronDown,
  ArrowRight,
  Flame,
} from 'lucide-react';
import { useCart, useUser } from '@/context';
import { ToastContainer } from '@/components/common';
import {
  MAIN_CATALOG_MENU,
  MainCategoryConfig,
  buildCategoryFilterUrl,
} from '@/constants/catalogMenu';

export const ClientLayout: React.FC = () => {
  const { totalCount } = useCart();
  const { user, isAdmin } = useUser();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchKeyword, setSearchKeyword] = useState('');
  const [openMenuKey, setOpenMenuKey] = useState<MainCategoryConfig['key'] | null>(null);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (searchKeyword.trim()) {
      navigate(`/products?keyword=${encodeURIComponent(searchKeyword.trim())}`);
    }
  };

  const activeCategoryParam = new URLSearchParams(location.search).get('category') || '';
  const isSaleActive =
    location.pathname === '/products' &&
    new URLSearchParams(location.search).get('sale') === 'true';

  const activeMegaMenu = MAIN_CATALOG_MENU.find((m) => m.key === openMenuKey) || null;

  return (
    <div className="min-h-screen flex flex-col bg-white text-[#0a0a0a]">
      {/* 1. TOP ANNOUNCEMENT BAR */}
      <div className="bg-[#1a2744] text-white text-xs py-2 px-6">
        <div className="max-w-7xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-2 text-center sm:text-left">
          <div className="font-medium tracking-wide">
            ⚡ MIỄN PHÍ SHIP đơn từ 499K &nbsp;|&nbsp; THU ĐÔNG 2026 — GIẢM ĐẾN 50% ⚡
          </div>
          <div className="flex items-center gap-4 text-slate-300">
            <span>Hotline: 1900 6868</span>
            {isAdmin && (
              <Link to="/admin/dashboard" className="text-amber-400 font-bold hover:underline flex items-center gap-1">
                <Zap className="h-3.5 w-3.5 fill-amber-400" />
                <span>Trang Quản Trị Admin</span>
              </Link>
            )}
          </div>
        </div>
      </div>

      {/* 2. MAIN NAVBAR + MEGA MENU */}
      <header
        className="sticky top-0 z-40 bg-white border-b border-slate-200 shadow-sm"
        onMouseLeave={() => setOpenMenuKey(null)}
      >
        <div className="max-w-7xl mx-auto px-6 h-20 flex items-center justify-between gap-6">
          {/* Brand Logo */}
          <Link to="/" className="flex items-center gap-2.5" onClick={() => setOpenMenuKey(null)}>
            <div className="h-9 w-9 rounded-lg bg-[#1a2744] text-white flex items-center justify-center font-bold text-lg shadow-sm">
              F
            </div>
            <span className="font-extrabold text-xl tracking-tight text-[#0a0a0a]">
              FashionStore
            </span>
          </Link>

          {/* Navigation Links: TRANG CHỦ | ÁO | QUẦN | GIÀY | SALE | ĐƠN HÀNG */}
          <nav className="hidden lg:flex items-center gap-7 text-xs font-bold tracking-wider uppercase h-full">
            <NavLink
              to="/"
              end
              onMouseEnter={() => setOpenMenuKey(null)}
              className={({ isActive }) =>
                `hover:text-blue-600 transition flex items-center h-full ${
                  isActive ? 'text-blue-600' : 'text-slate-700'
                }`
              }
            >
              TRANG CHỦ
            </NavLink>

            {MAIN_CATALOG_MENU.map((cat) => {
              const isActive =
                location.pathname === '/products' &&
                activeCategoryParam.toLowerCase() === cat.key.toLowerCase();
              const isOpen = openMenuKey === cat.key;
              return (
                <div
                  key={cat.key}
                  className="h-full flex items-center"
                  onMouseEnter={() => setOpenMenuKey(cat.key)}
                >
                  <Link
                    to={cat.path}
                    onClick={() => setOpenMenuKey(null)}
                    className={`flex items-center gap-1 h-full border-b-2 transition ${
                      isOpen || isActive
                        ? 'border-slate-900 text-slate-900'
                        : 'border-transparent text-slate-700 hover:text-blue-600'
                    }`}
                  >
                    <span>{cat.label}</span>
                    <ChevronDown
                      className={`h-3.5 w-3.5 transition-transform ${isOpen ? 'rotate-180' : ''}`}
                    />
                  </Link>
                </div>
              );
            })}

            <Link
              to="/products?sale=true"
              onMouseEnter={() => setOpenMenuKey(null)}
              onClick={() => setOpenMenuKey(null)}
              className={`font-extrabold hover:text-rose-700 flex items-center gap-1 h-full ${
                isSaleActive ? 'text-rose-700 underline underline-offset-4' : 'text-rose-600'
              }`}
            >
              <span>SALE 🔥</span>
            </Link>

            <NavLink
              to="/orders"
              onMouseEnter={() => setOpenMenuKey(null)}
              className={({ isActive }) =>
                `hover:text-blue-600 transition flex items-center h-full ${
                  isActive ? 'text-blue-600' : 'text-slate-700'
                }`
              }
            >
              ĐƠN HÀNG
            </NavLink>
          </nav>

          {/* Search Box */}
          <form onSubmit={handleSearchSubmit} className="hidden md:flex relative w-64 xl:w-72">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
            <input
              type="text"
              placeholder="Tìm kiếm sản phẩm..."
              value={searchKeyword}
              onChange={(e) => setSearchKeyword(e.target.value)}
              className="w-full rounded-full border border-slate-200 bg-slate-50 py-2 pl-9 pr-4 text-xs focus:bg-white focus:border-blue-600 focus:outline-none"
            />
          </form>

          {/* User & Cart Icons */}
          <div className="flex items-center gap-4">
            <Link
              to="/profile"
              className="flex items-center gap-2 text-slate-700 hover:text-blue-600 p-2 rounded-full hover:bg-slate-50 transition"
              title="Tài khoản"
            >
              <User className="h-5 w-5" />
              {user && <span className="hidden xl:inline text-xs font-semibold">{user.fullName}</span>}
            </Link>

            <Link
              to="/cart"
              className="relative p-2 text-slate-700 hover:text-blue-600 rounded-full hover:bg-slate-50 transition"
              title="Giỏ hàng"
            >
              <ShoppingBag className="h-5 w-5" />
              {totalCount > 0 && (
                <span className="absolute -top-1 -right-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-rose-600 px-1 text-[10px] font-bold text-white shadow-sm">
                  {totalCount}
                </span>
              )}
            </Link>
          </div>
        </div>

        {/* COOLMATE-STYLE DROPDOWN MEGA-MENU */}
        {activeMegaMenu && (
          <div className="hidden lg:block absolute left-0 right-0 top-full bg-white border-b border-slate-200 shadow-2xl z-50">
            <div className="max-w-7xl mx-auto px-8 py-8 grid grid-cols-12 gap-8">
              <div className="col-span-8 grid grid-cols-3 gap-8">
                {activeMegaMenu.columns.map((col) => (
                  <div key={col.title} className="space-y-3">
                    {col.titleLink ? (
                      <Link
                        to={col.titleLink}
                        onClick={() => setOpenMenuKey(null)}
                        className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wide text-slate-900 hover:text-blue-600 transition"
                      >
                        <span>{col.title}</span>
                        <ArrowRight className="h-3.5 w-3.5" />
                      </Link>
                    ) : (
                      <p className="text-xs font-extrabold uppercase tracking-wide text-slate-900">
                        {col.title}
                      </p>
                    )}

                    <ul className="space-y-2.5 text-xs">
                      {col.items.map((item) => (
                        <li key={item.label}>
                          <Link
                            to={buildCategoryFilterUrl(activeMegaMenu.key, item)}
                            onClick={() => setOpenMenuKey(null)}
                            className="text-slate-600 hover:text-blue-600 hover:font-semibold transition block"
                          >
                            {item.label}
                          </Link>
                        </li>
                      ))}
                    </ul>
                  </div>
                ))}
              </div>

              {/* Right highlight cards inside mega-menu */}
              <div className="col-span-4 space-y-3 border-l border-slate-100 pl-6">
                <Link
                  to={activeMegaMenu.path}
                  onClick={() => setOpenMenuKey(null)}
                  className="block rounded-2xl bg-gradient-to-r from-slate-900 to-[#1a2744] p-5 text-white hover:opacity-95 transition"
                >
                  <p className="text-[10px] font-bold uppercase tracking-widest text-amber-300">
                    BỘ SƯU TẬP 2026
                  </p>
                  <p className="text-sm font-extrabold mt-1">
                    Khám phá toàn bộ {activeMegaMenu.key} →
                  </p>
                  <p className="text-[11px] text-slate-300 mt-1">
                    Đầy đủ mẫu mới nhất & ưu đãi thành viên
                  </p>
                </Link>

                <Link
                  to={`/products?category=${encodeURIComponent(activeMegaMenu.key)}&sale=true`}
                  onClick={() => setOpenMenuKey(null)}
                  className="flex items-center justify-between rounded-2xl bg-rose-50 border border-rose-200 p-4 text-rose-800 hover:bg-rose-100/70 transition"
                >
                  <div>
                    <p className="text-xs font-extrabold flex items-center gap-1.5">
                      <Flame className="h-4 w-4 text-rose-600" />
                      <span>{activeMegaMenu.key} ĐANG GIẢM GIÁ</span>
                    </p>
                    <p className="text-[11px] text-rose-700 mt-0.5">
                      Xem các sản phẩm ưu đãi đến 50%
                    </p>
                  </div>
                  <ArrowRight className="h-4 w-4 text-rose-600 shrink-0" />
                </Link>
              </div>
            </div>
          </div>
        )}
      </header>

      {/* 3. MAIN CONTENT */}
      <main className="flex-1">
        <Outlet />
      </main>

      {/* 4. FOOTER */}
      <footer className="bg-slate-900 text-white mt-16">
        <div className="border-b border-white/10 py-8 px-6">
          <div className="max-w-7xl mx-auto grid grid-cols-2 md:grid-cols-4 gap-6 text-xs">
            <div className="flex items-center gap-3">
              <Truck className="h-6 w-6 text-blue-400" />
              <div>
                <p className="font-bold">Giao hàng miễn phí</p>
                <p className="text-slate-400">Đơn hàng từ 499.000đ</p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <RotateCcw className="h-6 w-6 text-emerald-400" />
              <div>
                <p className="font-bold">Đổi trả trong 30 ngày</p>
                <p className="text-slate-400">Thủ tục nhanh chóng</p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <ShieldCheck className="h-6 w-6 text-amber-400" />
              <div>
                <p className="font-bold">100% Chính hãng</p>
                <p className="text-slate-400">Cam kết chất lượng cao cấp</p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <Headphones className="h-6 w-6 text-purple-400" />
              <div>
                <p className="font-bold">Hỗ trợ 24/7</p>
                <p className="text-slate-400">Hotline: 1900 6868</p>
              </div>
            </div>
          </div>
        </div>

        <div className="max-w-7xl mx-auto py-12 px-6 grid grid-cols-2 md:grid-cols-4 gap-8 text-xs text-slate-400">
          <div>
            <h4 className="font-bold text-white text-sm mb-4">VỀ FASHIONSTORE</h4>
            <p className="leading-relaxed">
              Thương hiệu thời trang cao cấp đón đầu xu hướng với thiết kế hiện đại, chất liệu bền vững và trải nghiệm mua sắm tuyệt vời.
            </p>
          </div>
          <div>
            <h4 className="font-bold text-white text-sm mb-4">CHÍNH SÁCH</h4>
            <ul className="space-y-2">
              <li><Link to="/policy?section=shipping" className="hover:text-white">Chính sách giao nhận</Link></li>
              <li><Link to="/policy?section=return" className="hover:text-white">Chính sách đổi trả & bảo hành</Link></li>
              <li><Link to="/policy?section=privacy" className="hover:text-white">Chính sách bảo mật thông tin</Link></li>
              <li><Link to="/policy?section=loyalty" className="hover:text-white">Chương trình Khách hàng thân thiết</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="font-bold text-white text-sm mb-4">HỖ TRỢ KHÁCH HÀNG</h4>
            <ul className="space-y-2">
              <li><Link to="/orders" className="hover:text-white">Theo dõi tiến độ đơn hàng</Link></li>
              <li><Link to="/profile" className="hover:text-white">Tài khoản & Tích điểm</Link></li>
              <li><Link to="/cart" className="hover:text-white">Giỏ hàng của bạn</Link></li>
              {isAdmin && (
                <li><Link to="/admin/dashboard" className="text-amber-400 hover:underline">Hệ thống Quản trị Admin</Link></li>
              )}
            </ul>
          </div>
          <div>
            <h4 className="font-bold text-white text-sm mb-4">ĐĂNG KÝ NHẬN TIN</h4>
            <p className="mb-3">Nhận ngay voucher 50.000đ cho đơn hàng đầu tiên.</p>
            <div className="flex gap-2">
              <input
                type="email"
                placeholder="Email của bạn..."
                className="w-full rounded-lg bg-white/10 border border-white/20 px-3 py-2 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-blue-400"
              />
              <button
                onClick={() => alert('Cảm ơn bạn đã đăng ký nhận tin!')}
                className="bg-blue-600 text-white font-bold px-4 py-2 rounded-lg hover:bg-blue-700 transition"
              >
                Gửi
              </button>
            </div>
          </div>
        </div>

        <div className="border-t border-white/10 py-6 text-center text-[11px] text-slate-500">
          © 2026 FashionStore E-Commerce. All rights reserved.
        </div>
      </footer>

      {/* Global Toast Container */}
      <ToastContainer />
    </div>
  );
};
