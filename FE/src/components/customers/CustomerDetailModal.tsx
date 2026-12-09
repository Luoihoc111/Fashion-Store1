import React from 'react';
import { Customer, CustomerTier } from '@/types';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { formatCurrency, formatDateOnly } from '@/lib/utils';
import { Mail, Phone, MapPin, Calendar, Award } from 'lucide-react';

interface CustomerDetailModalProps {
  customer: Customer | null;
  isOpen: boolean;
  onClose: () => void;
  onUpdateTier: (id: string, tier: CustomerTier) => void;
}

export const CustomerDetailModal: React.FC<CustomerDetailModalProps> = ({
  customer,
  isOpen,
  onClose,
  onUpdateTier,
}) => {
  if (!customer) return null;

  const tiers: CustomerTier[] = ['Bronze', 'Silver', 'Gold', 'Diamond'];

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title="Thông tin khách hàng"
      description="Chi tiết hồ sơ, lịch sử mua hàng và hạng thành viên"
      size="md"
      footer={
        <Button variant="outline" size="sm" onClick={onClose}>
          Đóng
        </Button>
      }
    >
      <div className="space-y-5">
        {/* Customer Header Info */}
        <div className="flex items-center gap-4 p-4 rounded-[12px] bg-slate-50 dark:bg-slate-800/50 border border-slate-200 dark:border-slate-800">
          <img
            src={customer.avatar}
            alt={customer.name}
            className="h-16 w-16 rounded-full object-cover ring-2 ring-blue-500 shrink-0"
          />
          <div className="min-w-0">
            <h4 className="text-base font-bold text-slate-900 dark:text-slate-100 truncate">
              {customer.name}
            </h4>
            <div className="flex items-center gap-2 mt-1">
              <Badge variant="purple">{customer.tier} Member</Badge>
              <Badge variant={customer.status === 'active' ? 'success' : 'neutral'}>
                {customer.status === 'active' ? 'Hoạt động' : 'Tạm khóa'}
              </Badge>
            </div>
          </div>
        </div>

        {/* Contact details */}
        <div className="text-xs space-y-2 text-slate-600 dark:text-slate-300">
          <div className="flex items-center gap-2.5">
            <Mail className="h-4 w-4 text-slate-400 shrink-0" />
            <span>{customer.email}</span>
          </div>
          <div className="flex items-center gap-2.5">
            <Phone className="h-4 w-4 text-slate-400 shrink-0" />
            <span>{customer.phone}</span>
          </div>
          <div className="flex items-start gap-2.5">
            <MapPin className="h-4 w-4 text-slate-400 shrink-0 mt-0.5" />
            <span>{customer.address}</span>
          </div>
          <div className="flex items-center gap-2.5">
            <Calendar className="h-4 w-4 text-slate-400 shrink-0" />
            <span>Ngày đăng ký: {formatDateOnly(customer.joinedAt)}</span>
          </div>
        </div>

        {/* Purchase Summary */}
        <div className="grid grid-cols-2 gap-3 pt-2">
          <div className="p-3 rounded-[10px] border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-center">
            <span className="text-[11px] text-slate-400">Tổng đơn đã mua</span>
            <p className="text-lg font-bold text-slate-900 dark:text-slate-100">
              {customer.totalOrders} đơn
            </p>
          </div>
          <div className="p-3 rounded-[10px] border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-center">
            <span className="text-[11px] text-slate-400">Tổng tiền đã chi</span>
            <p className="text-lg font-bold text-blue-600 dark:text-blue-400">
              {formatCurrency(customer.totalSpent)}
            </p>
          </div>
        </div>

        {/* Change Tier Action */}
        <div className="pt-2 border-t border-slate-200 dark:border-slate-800">
          <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-2 flex items-center gap-1.5">
            <Award className="h-4 w-4 text-amber-500" />
            <span>Điều chỉnh hạng VIP:</span>
          </label>
          <div className="grid grid-cols-4 gap-2">
            {tiers.map((t) => (
              <button
                key={t}
                onClick={() => onUpdateTier(customer.id, t)}
                className={`py-1.5 text-xs font-semibold rounded-[8px] border transition ${
                  customer.tier === t
                    ? 'border-blue-600 bg-blue-50 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300 dark:border-blue-500'
                    : 'border-slate-200 hover:bg-slate-50 text-slate-600 dark:border-slate-800 dark:hover:bg-slate-800 dark:text-slate-300'
                }`}
              >
                {t}
              </button>
            ))}
          </div>
        </div>
      </div>
    </Modal>
  );
};

