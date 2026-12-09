import React, { useState, useMemo, useEffect } from 'react';
import { useOrderStore } from '@/store/useOrderStore';
import { OrderFilterBar, OrderTable, OrderDetailModal } from '@/components/orders';
import { Pagination } from '@/components/common/Pagination';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { Order } from '@/types';
import { exportToCsv } from '@/lib/exportCsv';
import { useDebounce } from '@/hooks/useDebounce';
import { toast } from '@/store/useToastStore';

export const OrdersPage: React.FC = () => {
  const {
    orders,
    searchQuery,
    selectedStatus,
    selectedDateRange,
    selectedOrder,
    currentPage,
    pageSize,
    fetchOrders,
    setSearchQuery,
    setSelectedStatus,
    setSelectedDateRange,
    setSelectedOrder,
    setCurrentPage,
    updateOrderStatus,
    deleteOrder,
  } = useOrderStore();

  useEffect(() => {
    fetchOrders();
  }, [fetchOrders]);

  const [deletingId, setDeletingId] = useState<string | null>(null);
  const debouncedSearch = useDebounce(searchQuery, 300);

  // Filter Logic
  const filteredOrders = useMemo(() => {
    return orders.filter((o) => {
      // Search
      const matchSearch =
        debouncedSearch === '' ||
        o.orderNumber.toLowerCase().includes(debouncedSearch.toLowerCase()) ||
        o.customerName.toLowerCase().includes(debouncedSearch.toLowerCase()) ||
        o.customerPhone.includes(debouncedSearch);

      // Status
      const matchStatus = selectedStatus === 'all' || o.status === selectedStatus;

      // Date Range (simple check based on createdAt)
      let matchDate = true;
      const orderDate = new Date(o.createdAt).getTime();
      const now = new Date().getTime();
      if (selectedDateRange === 'today') {
        matchDate = now - orderDate <= 24 * 60 * 60 * 1000;
      } else if (selectedDateRange === '7d') {
        matchDate = now - orderDate <= 7 * 24 * 60 * 60 * 1000;
      } else if (selectedDateRange === '30d') {
        matchDate = now - orderDate <= 30 * 24 * 60 * 60 * 1000;
      }

      return matchSearch && matchStatus && matchDate;
    });
  }, [orders, debouncedSearch, selectedStatus, selectedDateRange]);

  // Pagination Slice
  const totalItems = filteredOrders.length;
  const paginatedOrders = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return filteredOrders.slice(start, start + pageSize);
  }, [filteredOrders, currentPage, pageSize]);

  // Export CSV Handler
  const handleExportCsv = () => {
    const exportData = filteredOrders.map((o) => ({
      orderNumber: o.orderNumber,
      customerName: o.customerName,
      customerPhone: o.customerPhone,
      total: o.total,
      status: o.status,
      paymentMethod: o.paymentMethod,
      createdAt: o.createdAt,
      address: o.customerAddress,
    }));

    exportToCsv('Danh_sach_don_hang', exportData, [
      { key: 'orderNumber', label: 'Mã đơn' },
      { key: 'customerName', label: 'Tên khách hàng' },
      { key: 'customerPhone', label: 'Số điện thoại' },
      { key: 'total', label: 'Tổng tiền (VND)' },
      { key: 'status', label: 'Trạng thái đơn' },
      { key: 'paymentMethod', label: 'Thanh toán' },
      { key: 'createdAt', label: 'Ngày tạo' },
      { key: 'address', label: 'Địa chỉ giao' },
    ]);

    toast.success('Đã tải xuống file CSV danh sách đơn hàng thành công!');
  };

  return (
    <div className="space-y-5">
      {/* Title */}
      <div>
        <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          Quản lý Đơn hàng
        </h2>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
          Theo dõi, xử lý và cập nhật tiến độ giao vận của các đơn hàng mua sắm
        </p>
      </div>

      {/* Filter and Export Bar */}
      <OrderFilterBar
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
        selectedStatus={selectedStatus}
        onStatusChange={setSelectedStatus}
        selectedDateRange={selectedDateRange}
        onDateRangeChange={setSelectedDateRange}
        onExportCsv={handleExportCsv}
      />

      {/* Orders Table */}
      <OrderTable
        orders={paginatedOrders}
        onView={(order) => setSelectedOrder(order)}
        onDelete={(id) => setDeletingId(id)}
      />

      {/* Pagination */}
      <Pagination
        currentPage={currentPage}
        totalItems={totalItems}
        pageSize={pageSize}
        onPageChange={setCurrentPage}
      />

      {/* Order Detail Modal */}
      <OrderDetailModal
        order={selectedOrder}
        isOpen={Boolean(selectedOrder)}
        onClose={() => setSelectedOrder(null)}
        onUpdateStatus={updateOrderStatus}
      />

      {/* Delete Confirmation */}
      <ConfirmDialog
        isOpen={Boolean(deletingId)}
        onClose={() => setDeletingId(null)}
        onConfirm={() => {
          if (deletingId) {
            deleteOrder(deletingId);
            setDeletingId(null);
          }
        }}
        title="Xác nhận xóa đơn hàng"
        message="Đơn hàng này sẽ bị gỡ bỏ khỏi hệ thống theo dõi."
      />
    </div>
  );
};

