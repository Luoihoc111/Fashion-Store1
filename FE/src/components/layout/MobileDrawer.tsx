import React from 'react';
import { NavLink, Link, useNavigate } from 'react-router-dom';
import { Sparkles, X, LogOut, Store, ExternalLink } from 'lucide-react';
import { useThemeStore } from '@/store/useThemeStore';
import { useMessageStore } from '@/store/useMessageStore';
import { useOrderStore } from '@/store/useOrderStore';
import { useUser } from '@/context';
import { navigationItems } from './Sidebar';
import { cn } from '@/lib/utils';
import { toast } from '@/store/useToastStore';

export const MobileDrawer: React.FC = () => {
  const navigate = useNavigate();
  const { mobileDrawerOpen, setMobileDrawerOpen } = useThemeStore();
  const { conversations } = useMessageStore();
  const { orders } = useOrderStore();
  const { logout } = useUser();

  const totalUnreadMessages = conversations.reduce((acc, c) => acc + c.unreadCount, 0);
  const pendingOrdersCount = orders.filter((o) => o.status === 'pending').length;

  const handleLogout = () => {
    setMobileDrawerOpen(false);
    logout();
    toast.info('Đã đăng xuất tài khoản quản trị.');
    navigate('/login');
  };

  if (!mobileDrawerOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex md:hidden">
      {/* Backdrop */}
      <div
        className="fixed inset-0 bg-slate-900/60 backdrop-blur-sm transition-opacity"
        onClick={() => setMobileDrawerOpen(false)}
      />

      {/* Drawer Content */}
      <div className="relative flex w-[280px] max-w-[85vw] flex-1 flex-col bg-white p-4 shadow-2xl transition-all dark:bg-slate-900">
        <div className="flex items-center justify-between pb-4 border-b border-slate-100 dark:border-slate-800">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-[12px] bg-gradient-to-tr from-blue-600 to-indigo-600 text-white shadow-md">
              <Sparkles className="h-5 w-5" />
            </div>
            <div>
              <span className="font-extrabold text-sm tracking-tight text-slate-900 dark:text-slate-100">
                FashionAdmin
              </span>
              <p className="text-[10px] text-blue-600 dark:text-blue-400 font-semibold">
                SaaS Dashboard
              </p>
            </div>
          </div>
          <button
            onClick={() => setMobileDrawerOpen(false)}
            className="rounded-[8px] p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Quick Link to Client Shop */}
        <div className="pt-3 pb-1">
          <Link
            to="/"
            onClick={() => setMobileDrawerOpen(false)}
            className="flex items-center justify-between rounded-[10px] bg-blue-50 border border-blue-200 px-3 py-2 text-xs font-semibold text-blue-700 dark:bg-blue-950/40 dark:border-blue-900/50 dark:text-blue-300 hover:bg-blue-600 hover:text-white transition group"
          >
            <div className="flex items-center gap-2">
              <Store className="h-4 w-4 text-blue-600 group-hover:text-white dark:text-blue-400" />
              <span>Về trang chủ Shop</span>
            </div>
            <ExternalLink className="h-3 w-3 opacity-60 group-hover:opacity-100" />
          </Link>
        </div>

        {/* Links */}
        <nav className="flex-1 space-y-1 py-3 overflow-y-auto">
          {navigationItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.path}
                to={item.path}
                onClick={() => setMobileDrawerOpen(false)}
                className={({ isActive }) =>
                  cn(
                    'flex items-center justify-between rounded-[11px] px-3.5 py-2.5 text-xs font-semibold transition',
                    isActive
                      ? 'bg-blue-600 text-white shadow-sm'
                      : 'text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800/60'
                  )
                }
              >
                <div className="flex items-center gap-3">
                  <Icon className="h-4 w-4" />
                  <span>{item.name}</span>
                </div>
                {item.hasMsgBadge && totalUnreadMessages > 0 && (
                  <span className="flex h-5 w-5 items-center justify-center rounded-full bg-blue-500 text-[10px] font-bold text-white">
                    {totalUnreadMessages}
                  </span>
                )}
                {item.hasOrderBadge && pendingOrdersCount > 0 && (
                  <span className="flex h-5 min-w-[20px] px-1 items-center justify-center rounded-full bg-amber-500 text-[10px] font-bold text-white">
                    {pendingOrdersCount}
                  </span>
                )}
              </NavLink>
            );
          })}
        </nav>

        {/* Footer */}
        <div className="pt-3 border-t border-slate-100 dark:border-slate-800">
          <button
            onClick={handleLogout}
            className="flex w-full items-center gap-3 rounded-[11px] px-3.5 py-2.5 text-xs font-medium text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/30 cursor-pointer"
          >
            <LogOut className="h-4 w-4" />
            <span>Đăng xuất</span>
          </button>
        </div>
      </div>
    </div>
  );
};
