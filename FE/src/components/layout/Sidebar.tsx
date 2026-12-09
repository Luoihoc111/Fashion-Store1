import React from 'react';
import { NavLink, Link, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Package,
  FolderTree,
  ShoppingCart,
  Ticket,
  Users,
  BarChart3,
  MessageSquare,
  Settings,
  Sparkles,
  ChevronLeft,
  ChevronRight,
  LogOut,
  Store,
  ExternalLink,
} from 'lucide-react';
import { useThemeStore } from '@/store/useThemeStore';
import { useMessageStore } from '@/store/useMessageStore';
import { useOrderStore } from '@/store/useOrderStore';
import { useUser } from '@/context';
import { cn } from '@/lib/utils';
import { toast } from '@/store/useToastStore';

export const navigationItems = [
  { name: 'Dashboard', path: '/admin/dashboard', icon: LayoutDashboard },
  { name: 'Sản phẩm', path: '/admin/products', icon: Package },
  { name: 'Danh mục', path: '/admin/categories', icon: FolderTree },
  { name: 'Đơn hàng', path: '/admin/orders', icon: ShoppingCart, hasOrderBadge: true },
  { name: 'Phiếu giảm giá', path: '/admin/coupons', icon: Ticket },
  { name: 'Khách hàng', path: '/admin/customers', icon: Users },
  { name: 'Báo cáo & Phân tích', path: '/admin/analytics', icon: BarChart3 },
  { name: 'Tin nhắn', path: '/admin/messages', icon: MessageSquare, hasMsgBadge: true },
  { name: 'Cài đặt hệ thống', path: '/admin/settings', icon: Settings },
];

export const Sidebar: React.FC = () => {
  const navigate = useNavigate();
  const { sidebarCollapsed, toggleSidebar } = useThemeStore();
  const { conversations } = useMessageStore();
  const { orders } = useOrderStore();
  const { logout } = useUser();

  const totalUnreadMessages = conversations.reduce((acc, c) => acc + c.unreadCount, 0);
  const pendingOrdersCount = orders.filter((o) => o.status === 'pending').length;

  const handleLogout = () => {
    logout();
    toast.info('Đã đăng xuất tài khoản quản trị.');
    navigate('/login');
  };

  return (
    <aside
      className={cn(
        'hidden md:flex flex-col border-r border-slate-200 bg-white transition-all duration-300 select-none z-30 dark:border-slate-800 dark:bg-slate-900',
        sidebarCollapsed ? 'w-[76px]' : 'w-[260px]'
      )}
    >
      {/* Brand Logo Header */}
      <div className="flex h-16 items-center justify-between px-4 border-b border-slate-100 dark:border-slate-800">
        <div className="flex items-center gap-3 overflow-hidden">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[12px] bg-gradient-to-tr from-blue-600 to-indigo-600 text-white shadow-md shadow-blue-500/25">
            <Sparkles className="h-5 w-5" />
          </div>
          {!sidebarCollapsed && (
            <div className="flex flex-col">
              <span className="font-extrabold text-sm tracking-tight text-slate-900 dark:text-slate-100">
                FashionAdmin
              </span>
              <span className="text-[10px] font-semibold text-blue-600 dark:text-blue-400">
                SaaS Enterprise v2.0
              </span>
            </div>
          )}
        </div>

        {/* Collapse Button */}
        <button
          onClick={toggleSidebar}
          className="hidden lg:flex h-7 w-7 items-center justify-center rounded-[8px] text-slate-400 hover:bg-slate-100 hover:text-slate-700 transition dark:hover:bg-slate-800 dark:hover:text-slate-200"
          title={sidebarCollapsed ? 'Mở rộng sidebar' : 'Thu gọn sidebar'}
        >
          {sidebarCollapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
        </button>
      </div>

      {/* Quick Link to Client Shop */}
      <div className="px-3 pt-3 pb-1">
        <Link
          to="/"
          className={cn(
            'flex items-center rounded-[10px] bg-blue-50 border border-blue-200 text-xs font-semibold text-blue-700 dark:bg-blue-950/40 dark:border-blue-900/50 dark:text-blue-300 hover:bg-blue-600 hover:text-white transition group',
            sidebarCollapsed ? 'justify-center p-2.5' : 'justify-between px-3 py-2'
          )}
          title="Quay lại giao diện mua sắm của khách hàng"
        >
          <div className="flex items-center gap-2">
            <Store className="h-4 w-4 shrink-0 text-blue-600 group-hover:text-white dark:text-blue-400" />
            {!sidebarCollapsed && <span>Về trang chủ Shop</span>}
          </div>
          {!sidebarCollapsed && (
            <ExternalLink className="h-3 w-3 opacity-60 group-hover:opacity-100" />
          )}
        </Link>
      </div>

      {/* Navigation List */}
      <nav className="flex-1 space-y-1.5 p-3 overflow-y-auto">
        {!sidebarCollapsed && (
          <p className="px-3 pt-2 pb-1 text-[10px] font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500">
            Quản trị chính
          </p>
        )}
        {navigationItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.path}
              to={item.path}
              title={sidebarCollapsed ? item.name : undefined}
              className={({ isActive }) =>
                cn(
                  'group flex items-center rounded-[11px] px-3 py-2.5 text-xs font-semibold transition-all',
                  isActive
                    ? 'bg-blue-600 text-white shadow-sm shadow-blue-500/30'
                    : 'text-slate-600 hover:bg-slate-100/80 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800/60 dark:hover:text-slate-100',
                  sidebarCollapsed ? 'justify-center px-2' : 'justify-between'
                )
              }
            >
              <div className="flex items-center gap-3">
                <Icon className="h-4 w-4 shrink-0 transition-transform group-hover:scale-110" />
                {!sidebarCollapsed && <span>{item.name}</span>}
              </div>

              {!sidebarCollapsed && (
                <>
                  {item.hasMsgBadge && totalUnreadMessages > 0 && (
                    <span className="flex h-5 w-5 items-center justify-center rounded-full bg-blue-500 text-[10px] font-bold text-white shadow-sm">
                      {totalUnreadMessages}
                    </span>
                  )}
                  {item.hasOrderBadge && pendingOrdersCount > 0 && (
                    <span className="flex h-5 min-w-[20px] px-1 items-center justify-center rounded-full bg-amber-500 text-[10px] font-bold text-white shadow-sm">
                      {pendingOrdersCount}
                    </span>
                  )}
                </>
              )}
            </NavLink>
          );
        })}
      </nav>

      {/* Bottom Profile / Quick Action */}
      <div className="p-3 border-t border-slate-100 dark:border-slate-800">
        <button
          onClick={handleLogout}
          className={cn(
            'flex w-full items-center rounded-[11px] px-3 py-2 text-xs font-medium text-rose-600 transition hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-950/30 cursor-pointer',
            sidebarCollapsed ? 'justify-center px-2' : 'gap-3'
          )}
          title="Đăng xuất khỏi hệ thống"
        >
          <LogOut className="h-4 w-4 shrink-0" />
          {!sidebarCollapsed && <span>Đăng xuất</span>}
        </button>
      </div>
    </aside>
  );
};
