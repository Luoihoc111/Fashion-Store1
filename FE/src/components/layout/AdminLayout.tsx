import React from 'react';
import { Outlet, Link } from 'react-router-dom';
import { Sidebar } from './Sidebar';
import { Header } from './Header';
import { MobileDrawer } from './MobileDrawer';
import { ToastContainer } from '@/components/common';
import { useUser } from '@/context';
import { ShieldAlert } from 'lucide-react';

export const AdminLayout: React.FC = () => {
  const { user, isAdmin, logout } = useUser();

  if (!user || !isAdmin) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50 px-4">
        <div className="max-w-md w-full rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-lg space-y-4">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-rose-100 text-rose-600">
            <ShieldAlert className="h-7 w-7" />
          </div>
          <h2 className="text-lg font-bold text-slate-900">Cần tài khoản Quản trị (Admin)</h2>
          <p className="text-xs text-slate-500 leading-relaxed">
            {user
              ? `Bạn đang đăng nhập bằng tài khoản khách hàng (${user.phoneNumber} - ${user.role}), nên không có quyền sửa/xóa dữ liệu Admin.`
              : 'Bạn chưa đăng nhập. Vui lòng đăng nhập bằng tài khoản Admin để truy cập trang quản trị.'}
          </p>
          <div className="flex gap-3 pt-2">
            <Link
              to="/login"
              onClick={() => logout()}
              className="flex-1 rounded-xl bg-blue-600 py-2.5 text-xs font-bold text-white hover:bg-blue-700 transition"
            >
              Đăng nhập Admin
            </Link>
            <Link
              to="/"
              className="flex-1 rounded-xl border border-slate-200 py-2.5 text-xs font-bold text-slate-700 hover:bg-slate-50 transition"
            >
              Về trang chủ
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900 transition-colors dark:bg-slate-950 dark:text-slate-100">
      {/* Desktop Collapsible Sidebar */}
      <Sidebar />

      {/* Mobile Drawer */}
      <MobileDrawer />

      {/* Main Content Area */}
      <div className="flex flex-1 flex-col min-w-0">
        <Header />
        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>

      {/* Global Toast Container */}
      <ToastContainer />
    </div>
  );
};

