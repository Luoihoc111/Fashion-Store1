import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Menu,
  Sun,
  Moon,
  Bell,
  Search,
  Check,
  ChevronDown,
  Store,
  LogOut,
} from 'lucide-react';
import { useThemeStore } from '@/store/useThemeStore';
import { useSettingsStore } from '@/store/useSettingsStore';
import { useUser } from '@/context';
import { toast } from '@/store/useToastStore';

export const Header: React.FC = () => {
  const navigate = useNavigate();
  const { theme, toggleTheme, setMobileDrawerOpen } = useThemeStore();
  const { settings } = useSettingsStore();
  const { logout } = useUser();
  const [showNotifications, setShowNotifications] = useState(false);
  const [showUserMenu, setShowUserMenu] = useState(false);

  const notifications = [
    {
      id: 1,
      title: 'Đơn hàng mới #ORD-2026-8815',
      time: '10 phút trước',
      unread: true,
    },
    {
      id: 2,
      title: 'Sản phẩm "Áo Blazer" sắp hết hàng (còn 8 chiếc)',
      time: '1 giờ trước',
      unread: true,
    },
    {
      id: 3,
      title: 'Khách hàng VIP Lê Thảo Vy vừa nhắn tin',
      time: '2 giờ trước',
      unread: false,
    },
  ];

  const handleLogout = () => {
    setShowUserMenu(false);
    logout();
    toast.info('Đã đăng xuất tài khoản quản trị.');
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-20 flex h-16 w-full items-center justify-between border-b border-slate-200 bg-white/95 px-4 sm:px-6 backdrop-blur-md transition-colors dark:border-slate-800 dark:bg-slate-900/95">
      {/* Left: Mobile Menu Trigger & Global Search */}
      <div className="flex items-center gap-3 flex-1 max-w-md">
        <button
          onClick={() => setMobileDrawerOpen(true)}
          className="flex md:hidden h-9 w-9 items-center justify-center rounded-[10px] border border-slate-200 text-slate-600 hover:bg-slate-100 transition dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
          aria-label="Mở menu điều hướng"
        >
          <Menu className="h-5 w-5" />
        </button>

        {/* Global Search Bar */}
        <div className="relative w-full hidden sm:block">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400 dark:text-slate-500" />
          <input
            type="text"
            placeholder="Tìm kiếm nhanh đơn hàng, sản phẩm, khách hàng..."
            className="w-full rounded-[11px] border border-slate-200 bg-slate-50 py-1.5 pl-9 pr-3 text-xs text-slate-900 placeholder:text-slate-400 transition focus:border-blue-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:bg-slate-900"
          />
        </div>
      </div>

      {/* Right Action Icons */}
      <div className="flex items-center gap-2 sm:gap-3">
        {/* View Client Shop Button */}
        <Link
          to="/"
          className="flex items-center gap-1.5 rounded-[10px] border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50 hover:text-blue-600 hover:border-blue-300 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-300 dark:hover:bg-slate-900 dark:hover:text-blue-400"
          title="Quay lại giao diện mua sắm của khách hàng"
        >
          <Store className="h-4 w-4 text-blue-600 dark:text-blue-400" />
          <span className="hidden sm:inline">Về trang chủ Shop</span>
        </Link>

        {/* Theme Toggle Button */}
        <button
          onClick={toggleTheme}
          className="flex h-9 w-9 items-center justify-center rounded-[10px] border border-slate-200 text-slate-600 transition hover:bg-slate-100 hover:text-slate-900 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white"
          title={theme === 'dark' ? 'Chuyển sang giao diện sáng' : 'Chuyển sang giao diện tối'}
        >
          {theme === 'dark' ? (
            <Sun className="h-4 w-4 text-amber-400 fill-amber-400/20" />
          ) : (
            <Moon className="h-4 w-4 text-slate-600" />
          )}
        </button>

        {/* Notification Bell Dropdown */}
        <div className="relative">
          <button
            onClick={() => {
              setShowNotifications(!showNotifications);
              setShowUserMenu(false);
            }}
            className="relative flex h-9 w-9 items-center justify-center rounded-[10px] border border-slate-200 text-slate-600 transition hover:bg-slate-100 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
          >
            <Bell className="h-4 w-4" />
            <span className="absolute top-1.5 right-1.5 h-2 w-2 rounded-full bg-rose-500 ring-2 ring-white dark:ring-slate-900" />
          </button>

          {showNotifications && (
            <div className="absolute right-0 mt-2 w-80 rounded-[14px] border border-slate-200 bg-white p-3 shadow-xl z-50 dark:border-slate-800 dark:bg-slate-900">
              <div className="flex items-center justify-between pb-2 border-b border-slate-100 dark:border-slate-800">
                <span className="text-xs font-bold text-slate-900 dark:text-slate-100">
                  Thông báo hệ thống
                </span>
                <span className="text-[10px] font-semibold text-blue-600 dark:text-blue-400">
                  2 mới
                </span>
              </div>
              <div className="divide-y divide-slate-100 dark:divide-slate-800/60 max-h-60 overflow-y-auto">
                {notifications.map((n) => (
                  <div key={n.id} className="py-2.5 px-1 hover:bg-slate-50 dark:hover:bg-slate-800/40 rounded-[8px] transition">
                    <p className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                      {n.title}
                    </p>
                    <span className="text-[10px] text-slate-400 dark:text-slate-500">
                      {n.time}
                    </span>
                  </div>
                ))}
              </div>
              <button
                onClick={() => {
                  setShowNotifications(false);
                  toast.success('Đã đánh dấu xem tất cả thông báo');
                }}
                className="mt-2 flex w-full items-center justify-center gap-1 rounded-[8px] bg-slate-100 py-1.5 text-[11px] font-semibold text-slate-700 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700 transition"
              >
                <Check className="h-3 w-3" />
                <span>Đánh dấu đã đọc tất cả</span>
              </button>
            </div>
          )}
        </div>

        {/* User Profile Dropdown */}
        <div className="relative">
          <button
            onClick={() => {
              setShowUserMenu(!showUserMenu);
              setShowNotifications(false);
            }}
            className="flex items-center gap-2 rounded-[11px] border border-slate-200 p-1 pl-1.5 pr-2.5 transition hover:bg-slate-50 dark:border-slate-800 dark:hover:bg-slate-800"
          >
            <img
              src={settings.adminProfile.avatar}
              alt={settings.adminProfile.name}
              className="h-7 w-7 rounded-full object-cover ring-1 ring-blue-500"
            />
            <div className="hidden sm:flex flex-col text-left">
              <span className="text-xs font-bold text-slate-800 dark:text-slate-200 leading-tight">
                {settings.adminProfile.name}
              </span>
              <span className="text-[10px] text-slate-400 dark:text-slate-500 leading-tight">
                Super Admin
              </span>
            </div>
            <ChevronDown className="h-3.5 w-3.5 text-slate-400" />
          </button>

          {showUserMenu && (
            <div className="absolute right-0 mt-2 w-48 rounded-[14px] border border-slate-200 bg-white p-2 shadow-xl z-50 dark:border-slate-800 dark:bg-slate-900">
              <div className="px-3 py-2 border-b border-slate-100 dark:border-slate-800">
                <p className="text-xs font-bold text-slate-900 dark:text-slate-100 truncate">
                  {settings.adminProfile.name}
                </p>
                <p className="text-[10px] text-slate-400 truncate">
                  {settings.adminProfile.email}
                </p>
              </div>
              <div className="pt-1">
                <Link
                  to="/admin/settings"
                  onClick={() => setShowUserMenu(false)}
                  className="block w-full text-left rounded-[8px] px-3 py-1.5 text-xs text-slate-700 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800 transition"
                >
                  Cài đặt tài khoản
                </Link>
                <button
                  onClick={handleLogout}
                  className="flex items-center gap-2 w-full text-left rounded-[8px] px-3 py-1.5 text-xs font-medium text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/30 transition cursor-pointer"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  <span>Đăng xuất</span>
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
