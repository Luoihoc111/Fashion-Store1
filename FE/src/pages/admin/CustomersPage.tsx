import React, { useMemo, useEffect } from 'react';
import { useCustomerStore } from '@/store/useCustomerStore';
import { CustomerTable, CustomerDetailModal } from '@/components/customers';
import { Pagination } from '@/components/common/Pagination';
import { CustomerTier, CustomerStatus } from '@/types';
import { useDebounce } from '@/hooks/useDebounce';
import { Search } from 'lucide-react';

export const CustomersPage: React.FC = () => {
  const {
    customers,
    searchQuery,
    selectedTier,
    selectedStatus,
    selectedCustomer,
    currentPage,
    pageSize,
    fetchCustomers,
    setSearchQuery,
    setSelectedTier,
    setSelectedStatus,
    setSelectedCustomer,
    setCurrentPage,
    updateCustomerTier,
    updateCustomerStatus,
  } = useCustomerStore();

  useEffect(() => {
    fetchCustomers();
  }, [fetchCustomers]);

  const debouncedSearch = useDebounce(searchQuery, 300);

  const filteredCustomers = useMemo(() => {
    return customers.filter((c) => {
      const matchSearch =
        debouncedSearch === '' ||
        c.name.toLowerCase().includes(debouncedSearch.toLowerCase()) ||
        c.email.toLowerCase().includes(debouncedSearch.toLowerCase()) ||
        c.phone.includes(debouncedSearch);

      const matchTier = selectedTier === 'all' || c.tier === selectedTier;
      const matchStatus = selectedStatus === 'all' || c.status === selectedStatus;

      return matchSearch && matchTier && matchStatus;
    });
  }, [customers, debouncedSearch, selectedTier, selectedStatus]);

  const totalItems = filteredCustomers.length;
  const paginatedCustomers = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredCustomers.slice(start, start + pageSize);
  }, [filteredCustomers, currentPage, pageSize]);

  return (
    <div className="space-y-5">
      {/* Title */}
      <div>
        <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          Khách hàng & Hội viên
        </h2>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
          Danh sách khách hàng, điểm tích lũy, phân hạng VIP và tổng chi tiêu
        </p>
      </div>

      {/* Filter Bar */}
      <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-3 bg-white p-4 rounded-[14px] border border-slate-200 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="relative flex-1 max-w-md">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
          <input
            type="text"
            placeholder="Tìm theo tên khách, email, số điện thoại..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="w-full rounded-[10px] border border-slate-200 bg-slate-50 py-1.5 pl-9 pr-3 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {/* Tier Dropdown */}
          <select
            value={selectedTier}
            onChange={(e) => setSelectedTier(e.target.value as CustomerTier | 'all')}
            className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
          >
            <option value="all">Tất cả thứ hạng</option>
            <option value="Diamond">Hạng Diamond</option>
            <option value="Gold">Hạng Gold</option>
            <option value="Silver">Hạng Silver</option>
            <option value="Bronze">Hạng Bronze</option>
          </select>

          {/* Status Dropdown */}
          <select
            value={selectedStatus}
            onChange={(e) => setSelectedStatus(e.target.value as CustomerStatus | 'all')}
            className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-blue-500 focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
          >
            <option value="all">Tất cả trạng thái</option>
            <option value="active">Đang hoạt động</option>
            <option value="inactive">Tạm khóa</option>
          </select>
        </div>
      </div>

      {/* Customer Table */}
      <CustomerTable
        customers={paginatedCustomers}
        onView={(cust) => setSelectedCustomer(cust)}
        onToggleStatus={(id, current) =>
          updateCustomerStatus(id, current as CustomerStatus)
        }
      />

      {/* Pagination */}
      <Pagination
        currentPage={currentPage}
        totalItems={totalItems}
        pageSize={pageSize}
        onPageChange={setCurrentPage}
      />

      {/* Customer Detail Modal */}
      <CustomerDetailModal
        customer={selectedCustomer}
        isOpen={Boolean(selectedCustomer)}
        onClose={() => setSelectedCustomer(null)}
        onUpdateTier={updateCustomerTier}
      />
    </div>
  );
};

