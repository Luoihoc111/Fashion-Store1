import React from 'react';
import { Search, Download } from 'lucide-react';
import { Button } from '@/components/common/Button';
import { OrderStatus } from '@/types';

interface OrderFilterBarProps {
  searchQuery: string;
  onSearchChange: (q: string) => void;
  selectedStatus: OrderStatus | 'all';
  onStatusChange: (status: OrderStatus | 'all') => void;
  selectedDateRange: 'all' | 'today' | '7d' | '30d';
  onDateRangeChange: (range: 'all' | 'today' | '7d' | '30d') => void;
  onExportCsv: () => void;
}

export const OrderFilterBar: React.FC<OrderFilterBarProps> = ({
  searchQuery,
  onSearchChange,
  selectedStatus,
  onStatusChange,
  selectedDateRange,
  onDateRangeChange,
  onExportCsv,
}) => {
  return (
    <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-3 bg-white p-4 rounded-[14px] border border-slate-200 shadow-sm dark:border-slate-800 dark:bg-slate-900">
      {/* Search Input */}
      <div className="relative flex-1 max-w-md">
        <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
        <input
          type="text"
          placeholder="Tìm theo mã đơn, khách hàng, số điện thoại..."
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          className="w-full rounded-[10px] border border-slate-200 bg-slate-50 py-1.5 pl-9 pr-3 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100"
        />
      </div>

      {/* Filter Dropdowns & Export */}
      <div className="flex flex-wrap items-center gap-2">
        {/* Status Dropdown */}
        <select
          value={selectedStatus}
          onChange={(e) => onStatusChange(e.target.value as OrderStatus | 'all')}
          className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
        >
          <option value="all">Tất cả trạng thái</option>
          <option value="pending">Chờ duyệt</option>
          <option value="processing">Đang xử lý</option>
          <option value="shipped">Đang giao</option>
          <option value="delivered">Đã giao</option>
          <option value="cancelled">Đã hủy</option>
        </select>

        {/* Date Filter Dropdown */}
        <select
          value={selectedDateRange}
          onChange={(e) => onDateRangeChange(e.target.value as 'all' | 'today' | '7d' | '30d')}
          className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
        >
          <option value="all">Toàn bộ thời gian</option>
          <option value="today">Hôm nay</option>
          <option value="7d">7 ngày qua</option>
          <option value="30d">30 ngày qua</option>
        </select>

        {/* Export CSV Button */}
        <Button
          onClick={onExportCsv}
          variant="outline"
          size="sm"
          leftIcon={<Download className="h-4 w-4" />}
          className="ml-auto lg:ml-0"
        >
          Xuất dữ liệu CSV
        </Button>
      </div>
    </div>
  );
};

