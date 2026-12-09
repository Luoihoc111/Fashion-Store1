import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Ticket,
  Plus,
  Gift,
  Search,
  Edit2,
  Trash2,
  Users,
  Package,
  Globe,
  Clock,
  CheckCircle2,
  XCircle,
} from 'lucide-react';
import {
  authService,
  couponService,
  CouponApiResponse,
  productService,
  ProductApiResponse,
  UserApiResponse,
} from '@/services';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { Modal } from '@/components/common/Modal';
import { Input } from '@/components/common/Input';
import { Select } from '@/components/common/Select';
import { ConfirmDialog } from '@/components/common/ConfirmDialog';
import { formatCurrency } from '@/lib/utils';
import { toast } from '@/store/useToastStore';

function toDateTimeLocalInput(iso?: string | null): string {
  if (!iso) return '';
  if (iso.includes('T')) return iso.slice(0, 16);
  return '';
}

function toIsoSecondsOrNull(val: string): string | null {
  if (!val) return null;
  return val.length === 16 ? `${val}:00` : val;
}

function formatDateTimeDisplay(iso?: string | null): string {
  if (!iso) return 'Không giới hạn';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(d);
}

export const CouponsPage: React.FC = () => {
  const [coupons, setCoupons] = useState<CouponApiResponse[]>([]);
  const [products, setProducts] = useState<ProductApiResponse[]>([]);
  const [users, setUsers] = useState<UserApiResponse[]>([]);
  const [loading, setLoading] = useState(false);

  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState<'all' | 'active' | 'inactive' | 'expired'>('all');
  const [scopeFilter, setScopeFilter] = useState<'all' | 'global' | 'product' | 'personal'>('all');

  // Create / Edit Modal state
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingCoupon, setEditingCoupon] = useState<CouponApiResponse | null>(null);
  const [deletingId, setDeletingId] = useState<number | null>(null);

  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [isPercent, setIsPercent] = useState(true);
  const [discountAmount, setDiscountAmount] = useState<number | ''>(10);
  const [maxDiscountAmount, setMaxDiscountAmount] = useState<number | ''>('');
  const [minOrderValue, setMinOrderValue] = useState<number | ''>(0);
  const [applyToAll, setApplyToAll] = useState(true);
  const [productId, setProductId] = useState<string>('');
  const [assignedUserId, setAssignedUserId] = useState<string>('');
  const [startsAt, setStartsAt] = useState('');
  const [expiresAt, setExpiresAt] = useState('');
  const [usageLimit, setUsageLimit] = useState<number | ''>('');
  const [active, setActive] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  // Grant to multiple users Modal state
  const [isGrantOpen, setIsGrantOpen] = useState(false);
  const [grantUserSearch, setGrantUserSearch] = useState('');
  const [selectedUserIds, setSelectedUserIds] = useState<number[]>([]);
  const [grantPrefix, setGrantPrefix] = useState('GIFT');
  const [grantName, setGrantName] = useState('Ưu đãi hội viên thân thiết');
  const [grantIsPercent, setGrantIsPercent] = useState(false);
  const [grantDiscountAmount, setGrantDiscountAmount] = useState<number | ''>(50000);
  const [grantMaxDiscount, setGrantMaxDiscount] = useState<number | ''>('');
  const [grantMinOrderValue, setGrantMinOrderValue] = useState<number | ''>(200000);
  const [grantApplyToAll, setGrantApplyToAll] = useState(true);
  const [grantProductId, setGrantProductId] = useState<string>('');
  const [grantStartsAt, setGrantStartsAt] = useState('');
  const [grantExpiresAt, setGrantExpiresAt] = useState('');
  const [grantUsageLimit, setGrantUsageLimit] = useState<number | ''>(1);

  const fetchAll = useCallback(async () => {
    setLoading(true);
    try {
      const [couponRes, prodRes, userRes] = await Promise.all([
        couponService.getAllAdmin({ page: 0, limit: 100 }),
        productService.search({ page: 0, limit: 100 }),
        authService.getAllUsers({ page: 0, limit: 100 }),
      ]);
      setCoupons(couponRes.data || []);
      setProducts(prodRes.data || []);
      setUsers(userRes.data || []);
    } catch {
      toast.error('Không thể tải dữ liệu phiếu giảm giá.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchAll();
  }, [fetchAll]);

  const now = new Date();

  const isExpiredCoupon = (c: CouponApiResponse) => {
    if (c.expired) return true;
    if (c.expires_at && new Date(c.expires_at) < now) return true;
    return false;
  };

  const isExhaustedCoupon = (c: CouponApiResponse) => {
    if (c.used) return true;
    if (c.usage_limit != null && (c.used_count ?? 0) >= c.usage_limit) return true;
    return false;
  };

  const stats = useMemo(() => {
    const total = coupons.length;
    const activeCount = coupons.filter(
      (c) => c.active && !isExpiredCoupon(c) && !isExhaustedCoupon(c)
    ).length;
    const personalCount = coupons.filter((c) => c.assigned_user_id != null).length;
    const expiredOrUsedCount = coupons.filter(
      (c) => isExpiredCoupon(c) || isExhaustedCoupon(c)
    ).length;
    return { total, activeCount, personalCount, expiredOrUsedCount };
  }, [coupons]);

  const filteredCoupons = useMemo(() => {
    return coupons.filter((c) => {
      const q = searchQuery.trim().toLowerCase();
      const matchSearch =
        !q ||
        c.code.toLowerCase().includes(q) ||
        c.name.toLowerCase().includes(q) ||
        (c.product_name || '').toLowerCase().includes(q) ||
        (c.assigned_user_name || '').toLowerCase().includes(q) ||
        (c.assigned_user_phone || '').includes(q);

      const expired = isExpiredCoupon(c);
      const matchStatus =
        statusFilter === 'all' ||
        (statusFilter === 'active' && c.active && !expired) ||
        (statusFilter === 'inactive' && !c.active) ||
        (statusFilter === 'expired' && expired);

      const matchScope =
        scopeFilter === 'all' ||
        (scopeFilter === 'global' && c.apply_to_all) ||
        (scopeFilter === 'product' && !c.apply_to_all) ||
        (scopeFilter === 'personal' && c.assigned_user_id != null);

      return matchSearch && matchStatus && matchScope;
    });
  }, [coupons, searchQuery, statusFilter, scopeFilter]);

  const openCreateModal = () => {
    setEditingCoupon(null);
    setCode('');
    setName('');
    setIsPercent(true);
    setDiscountAmount(10);
    setMaxDiscountAmount('');
    setMinOrderValue(0);
    setApplyToAll(true);
    setProductId(products[0]?.id ? String(products[0].id) : '');
    setAssignedUserId('');
    setStartsAt('');
    setExpiresAt('');
    setUsageLimit('');
    setActive(true);
    setIsFormOpen(true);
  };

  const openEditModal = (c: CouponApiResponse) => {
    setEditingCoupon(c);
    setCode(c.code);
    setName(c.name);
    setIsPercent(Boolean(c.is_percent));
    setDiscountAmount(c.discount_amount);
    setMaxDiscountAmount(c.max_discount_amount ?? '');
    setMinOrderValue(c.min_order_value ?? 0);
    setApplyToAll(Boolean(c.apply_to_all));
    setProductId(c.product_id ? String(c.product_id) : products[0]?.id ? String(products[0].id) : '');
    setAssignedUserId(c.assigned_user_id ? String(c.assigned_user_id) : '');
    setStartsAt(toDateTimeLocalInput(c.starts_at));
    setExpiresAt(toDateTimeLocalInput(c.expires_at));
    setUsageLimit(c.usage_limit ?? '');
    setActive(Boolean(c.active));
    setIsFormOpen(true);
  };

  const handleSaveCoupon = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!code.trim() || !name.trim() || !discountAmount || Number(discountAmount) <= 0) {
      toast.warning('Vui lòng nhập đầy đủ mã phiếu, tên và mức giảm hợp lệ.');
      return;
    }
    if (!applyToAll && !productId) {
      toast.warning('Vui lòng chọn sản phẩm cụ thể khi áp dụng theo sản phẩm.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        code: code.trim().toUpperCase(),
        name: name.trim(),
        active,
        discount_amount: Number(discountAmount),
        is_percent: isPercent,
        max_discount_amount: maxDiscountAmount !== '' ? Number(maxDiscountAmount) : null,
        min_order_value: applyToAll && minOrderValue !== '' ? Number(minOrderValue) : 0,
        apply_to_all: applyToAll,
        product_id: applyToAll ? null : Number(productId),
        assigned_user_id: assignedUserId ? Number(assignedUserId) : editingCoupon ? 0 : null,
        starts_at: toIsoSecondsOrNull(startsAt),
        expires_at: toIsoSecondsOrNull(expiresAt),
        usage_limit: usageLimit !== '' ? Number(usageLimit) : null,
      };

      if (editingCoupon) {
        await couponService.update(editingCoupon.id, payload);
        toast.success(`Đã cập nhật phiếu giảm giá "${payload.code}"`);
      } else {
        await couponService.create(payload);
        toast.success(`Đã tạo phiếu giảm giá "${payload.code}"`);
      }
      setIsFormOpen(false);
      await fetchAll();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể lưu phiếu giảm giá.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteCoupon = async (id: number) => {
    try {
      await couponService.delete(id);
      toast.info('Đã vô hiệu hóa phiếu giảm giá.');
      await fetchAll();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể xóa phiếu giảm giá.');
    }
  };

  const openGrantModal = () => {
    setSelectedUserIds([]);
    setGrantUserSearch('');
    setGrantPrefix('GIFT');
    setGrantName('Ưu đãi hội viên thân thiết');
    setGrantIsPercent(false);
    setGrantDiscountAmount(50000);
    setGrantMaxDiscount('');
    setGrantMinOrderValue(200000);
    setGrantApplyToAll(true);
    setGrantProductId(products[0]?.id ? String(products[0].id) : '');
    setGrantStartsAt('');
    setGrantExpiresAt('');
    setGrantUsageLimit(1);
    setIsGrantOpen(true);
  };

  const handleGrantSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (selectedUserIds.length === 0) {
      toast.warning('Vui lòng chọn ít nhất 1 khách hàng để cấp phiếu.');
      return;
    }
    if (!grantName.trim() || !grantDiscountAmount || Number(grantDiscountAmount) <= 0) {
      toast.warning('Vui lòng nhập tên chương trình và mức giảm hợp lệ.');
      return;
    }
    if (!grantApplyToAll && !grantProductId) {
      toast.warning('Vui lòng chọn sản phẩm cụ thể.');
      return;
    }

    setSubmitting(true);
    try {
      const res = await couponService.grantToUsers({
        user_ids: selectedUserIds,
        code_prefix: grantPrefix.trim() || 'GIFT',
        name: grantName.trim(),
        discount_amount: Number(grantDiscountAmount),
        is_percent: grantIsPercent,
        max_discount_amount: grantMaxDiscount !== '' ? Number(grantMaxDiscount) : null,
        min_order_value: grantApplyToAll && grantMinOrderValue !== '' ? Number(grantMinOrderValue) : 0,
        apply_to_all: grantApplyToAll,
        product_id: grantApplyToAll ? null : Number(grantProductId),
        starts_at: toIsoSecondsOrNull(grantStartsAt),
        expires_at: toIsoSecondsOrNull(grantExpiresAt),
        usage_limit: grantUsageLimit !== '' ? Number(grantUsageLimit) : 1,
      });
      toast.success(res.message || `Đã cấp phiếu giảm giá cho ${selectedUserIds.length} khách hàng!`);
      setIsGrantOpen(false);
      await fetchAll();
    } catch (err: any) {
      toast.error(err?.response?.data?.message || 'Không thể cấp phiếu giảm giá.');
    } finally {
      setSubmitting(false);
    }
  };

  const filteredGrantUsers = useMemo(() => {
    const q = grantUserSearch.trim().toLowerCase();
    return users.filter(
      (u) =>
        !q ||
        u.fullname.toLowerCase().includes(q) ||
        u.phone_number.includes(q)
    );
  }, [users, grantUserSearch]);

  const toggleGrantUser = (uid: number) => {
    setSelectedUserIds((prev) =>
      prev.includes(uid) ? prev.filter((id) => id !== uid) : [...prev, uid]
    );
  };

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
            Quản lý Phiếu giảm giá (Voucher)
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            Cấp phiếu theo từng khách hàng, giới hạn thời gian, mức giá tối thiểu và phạm vi sản phẩm
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <Button variant="outline" onClick={openGrantModal} className="gap-1.5">
            <Gift className="h-4 w-4 text-amber-500" />
            <span>Cấp phiếu cho người dùng</span>
          </Button>
          <Button onClick={openCreateModal} className="gap-1.5">
            <Plus className="h-4 w-4" />
            <span>Tạo phiếu mới</span>
          </Button>
        </div>
      </div>

      {/* Summary cards */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="rounded-[14px] border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center justify-between text-xs text-slate-500">
            <span>Tổng số phiếu</span>
            <Ticket className="h-4 w-4 text-blue-600" />
          </div>
          <p className="text-2xl font-black text-slate-900 dark:text-slate-100 mt-1">{stats.total}</p>
        </div>
        <div className="rounded-[14px] border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center justify-between text-xs text-slate-500">
            <span>Đang hiệu lực</span>
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="text-2xl font-black text-emerald-600 mt-1">{stats.activeCount}</p>
        </div>
        <div className="rounded-[14px] border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center justify-between text-xs text-slate-500">
            <span>Cấp riêng cá nhân</span>
            <Users className="h-4 w-4 text-purple-600" />
          </div>
          <p className="text-2xl font-black text-purple-600 mt-1">{stats.personalCount}</p>
        </div>
        <div className="rounded-[14px] border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
          <div className="flex items-center justify-between text-xs text-slate-500">
            <span>Hết hạn / Hết lượt</span>
            <XCircle className="h-4 w-4 text-rose-500" />
          </div>
          <p className="text-2xl font-black text-rose-600 mt-1">{stats.expiredOrUsedCount}</p>
        </div>
      </div>

      {/* Filters */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3 bg-white p-4 rounded-[14px] border border-slate-200 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <div className="relative flex-1 max-w-md">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
          <input
            type="text"
            placeholder="Tìm theo mã phiếu, tên, sản phẩm hoặc SĐT người nhận..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="w-full rounded-[10px] border border-slate-200 bg-slate-50 py-1.5 pl-9 pr-3 text-xs text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:bg-white focus:outline-none dark:border-slate-800 dark:bg-slate-950 dark:text-slate-100"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            value={scopeFilter}
            onChange={(e) => setScopeFilter(e.target.value as any)}
            className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
          >
            <option value="all">Tất cả phạm vi</option>
            <option value="global">Toàn bộ sản phẩm</option>
            <option value="product">Sản phẩm cụ thể</option>
            <option value="personal">Cấp riêng hội viên</option>
          </select>

          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as any)}
            className="rounded-[10px] border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-700 dark:border-slate-800 dark:bg-slate-950 dark:text-slate-200"
          >
            <option value="all">Tất cả trạng thái</option>
            <option value="active">Đang hoạt động</option>
            <option value="inactive">Đã tạm tắt</option>
            <option value="expired">Đã hết hạn</option>
          </select>
        </div>
      </div>

      {/* Table */}
      <div className="rounded-[14px] border border-slate-200 bg-white shadow-sm overflow-hidden dark:border-slate-800 dark:bg-slate-900">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-[11px] font-bold text-slate-500 uppercase tracking-wider border-b border-slate-200 dark:bg-slate-800/60 dark:text-slate-400 dark:border-slate-800">
              <tr>
                <th className="py-3 px-4">Mã & Tên phiếu</th>
                <th className="py-3 px-3">Mức giảm</th>
                <th className="py-3 px-3">Phạm vi áp dụng</th>
                <th className="py-3 px-3">Đơn tối thiểu</th>
                <th className="py-3 px-3">Đối tượng nhận</th>
                <th className="py-3 px-3">Thời hạn</th>
                <th className="py-3 px-3">Lượt dùng</th>
                <th className="py-3 px-3">Trạng thái</th>
                <th className="py-3 px-4 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 font-medium">
              {loading ? (
                <tr>
                  <td colSpan={9} className="py-10 text-center text-slate-400">
                    Đang tải danh sách phiếu giảm giá...
                  </td>
                </tr>
              ) : filteredCoupons.length === 0 ? (
                <tr>
                  <td colSpan={9} className="py-10 text-center text-slate-400">
                    Chưa có phiếu giảm giá nào phù hợp.
                  </td>
                </tr>
              ) : (
                filteredCoupons.map((c) => {
                  const expired = isExpiredCoupon(c);
                  const exhausted = isExhaustedCoupon(c);
                  return (
                    <tr key={c.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/40 transition-colors">
                      <td className="py-3 px-4">
                        <div className="font-mono font-bold text-blue-600 dark:text-blue-400">{c.code}</div>
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">{c.name}</div>
                      </td>
                      <td className="py-3 px-3">
                        <div className="font-bold text-slate-900 dark:text-slate-100">
                          {c.is_percent ? `-${c.discount_amount}%` : `-${formatCurrency(c.discount_amount)}`}
                        </div>
                        {c.is_percent && c.max_discount_amount ? (
                          <div className="text-[11px] text-slate-400">
                            Tối đa {formatCurrency(c.max_discount_amount)}
                          </div>
                        ) : null}
                      </td>
                      <td className="py-3 px-3">
                        {c.apply_to_all ? (
                          <span className="inline-flex items-center gap-1 text-emerald-700 dark:text-emerald-400 font-semibold">
                            <Globe className="h-3.5 w-3.5" />
                            Toàn sản phẩm
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 text-indigo-700 dark:text-indigo-400 font-semibold max-w-[180px] truncate" title={c.product_name || ''}>
                            <Package className="h-3.5 w-3.5 shrink-0" />
                            {c.product_name || `SP #${c.product_id}`}
                          </span>
                        )}
                      </td>
                      <td className="py-3 px-3 font-semibold text-slate-700 dark:text-slate-300">
                        {(c.min_order_value ?? 0) > 0
                          ? formatCurrency(c.min_order_value!)
                          : 'Không yêu cầu'}
                      </td>
                      <td className="py-3 px-3">
                        {c.assigned_user_id ? (
                          <div>
                            <div className="font-semibold text-purple-700 dark:text-purple-400">
                              {c.assigned_user_name || `User #${c.assigned_user_id}`}
                            </div>
                            <div className="text-[11px] text-slate-400">{c.assigned_user_phone}</div>
                          </div>
                        ) : (
                          <span className="text-slate-500">Công khai</span>
                        )}
                      </td>
                      <td className="py-3 px-3 text-[11px] text-slate-500 dark:text-slate-400">
                        <div className="flex items-center gap-1">
                          <Clock className="h-3 w-3 shrink-0" />
                          <span>{c.expires_at ? formatDateTimeDisplay(c.expires_at) : 'Vô thời hạn'}</span>
                        </div>
                        {c.starts_at && (
                          <div className="text-[10px] text-slate-400">
                            Từ {formatDateTimeDisplay(c.starts_at)}
                          </div>
                        )}
                      </td>
                      <td className="py-3 px-3 font-semibold text-slate-700 dark:text-slate-300">
                        {c.used_count ?? 0} / {c.usage_limit ?? '∞'}
                      </td>
                      <td className="py-3 px-3">
                        {!c.active ? (
                          <Badge variant="neutral">Tạm tắt</Badge>
                        ) : expired ? (
                          <Badge variant="error">Hết hạn</Badge>
                        ) : exhausted ? (
                          <Badge variant="warning">Hết lượt</Badge>
                        ) : (
                          <Badge variant="success">Hoạt động</Badge>
                        )}
                      </td>
                      <td className="py-3 px-4 text-right">
                        <div className="inline-flex items-center gap-1">
                          <button
                            onClick={() => openEditModal(c)}
                            className="rounded-[8px] p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800"
                            title="Sửa phiếu"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          <button
                            onClick={() => setDeletingId(c.id)}
                            className="rounded-[8px] p-1.5 text-slate-500 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40"
                            title="Vô hiệu hóa phiếu"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create / Edit Modal */}
      <Modal
        isOpen={isFormOpen}
        onClose={() => setIsFormOpen(false)}
        title={editingCoupon ? `Chỉnh sửa phiếu ${editingCoupon.code}` : 'Tạo phiếu giảm giá mới'}
        description="Cài đặt giá trị giảm, mức giá đơn tối thiểu, thời hạn và phạm vi áp dụng"
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setIsFormOpen(false)} type="button">
              Hủy
            </Button>
            <Button onClick={handleSaveCoupon} disabled={submitting} type="submit">
              {submitting ? 'Đang lưu...' : editingCoupon ? 'Lưu thay đổi' : 'Tạo phiếu'}
            </Button>
          </>
        }
      >
        <form onSubmit={handleSaveCoupon} className="space-y-4 text-xs">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Mã giảm giá *"
              placeholder="VD: SALE20, VIP50K..."
              value={code}
              onChange={(e) => setCode(e.target.value.toUpperCase())}
            />
            <Input
              label="Tên chương trình *"
              placeholder="VD: Giảm giá đơn từ 500k"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Select
              label="Loại giảm giá"
              value={isPercent ? 'percent' : 'amount'}
              onChange={(e) => setIsPercent(e.target.value === 'percent')}
            >
              <option value="percent">Theo phần trăm (%)</option>
              <option value="amount">Số tiền cố định (VND)</option>
            </Select>
            <Input
              label={isPercent ? 'Phần trăm giảm (%) *' : 'Số tiền giảm (VND) *'}
              type="number"
              value={discountAmount}
              onChange={(e) => setDiscountAmount(e.target.value === '' ? '' : Number(e.target.value))}
            />
            <Input
              label="Giảm tối đa (VND)"
              type="number"
              placeholder={isPercent ? 'VD: 200000' : 'Không áp dụng'}
              disabled={!isPercent}
              value={maxDiscountAmount}
              onChange={(e) => setMaxDiscountAmount(e.target.value === '' ? '' : Number(e.target.value))}
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Select
              label="Phạm vi sản phẩm"
              value={applyToAll ? 'all' : 'product'}
              onChange={(e) => {
                const isAll = e.target.value === 'all';
                setApplyToAll(isAll);
                if (!isAll) setMinOrderValue(0);
              }}
            >
              <option value="all">Áp dụng toàn bộ sản phẩm</option>
              <option value="product">Chỉ 1 sản phẩm cụ thể</option>
            </Select>

            {!applyToAll ? (
              <Select
                label="Chọn sản phẩm áp dụng *"
                value={productId}
                onChange={(e) => setProductId(e.target.value)}
              >
                {products.map((p) => (
                  <option key={p.id} value={p.id}>
                    #{p.id} - {p.name} ({formatCurrency(p.display_price ?? p.price)})
                  </option>
                ))}
              </Select>
            ) : (
              <Input
                label="Đơn hàng tối thiểu (VND)"
                type="number"
                placeholder="0 = không giới hạn"
                value={minOrderValue}
                onChange={(e) => setMinOrderValue(e.target.value === '' ? '' : Number(e.target.value))}
              />
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Giới hạn tổng lượt sử dụng"
              type="number"
              placeholder="Để trống = không giới hạn"
              value={usageLimit}
              onChange={(e) => setUsageLimit(e.target.value === '' ? '' : Number(e.target.value))}
            />
            <Select
              label="Đối tượng áp dụng"
              value={assignedUserId}
              onChange={(e) => setAssignedUserId(e.target.value)}
            >
              <option value="">Công khai (mọi khách hàng)</option>
              {users.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.fullname} ({u.phone_number})
                </option>
              ))}
            </Select>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Bắt đầu từ
              </label>
              <input
                type="datetime-local"
                value={startsAt}
                onChange={(e) => setStartsAt(e.target.value)}
                className="w-full rounded-[10px] border border-slate-200 bg-white p-2 text-xs dark:border-slate-800 dark:bg-slate-900"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Hết hạn lúc
              </label>
              <input
                type="datetime-local"
                value={expiresAt}
                onChange={(e) => setExpiresAt(e.target.value)}
                className="w-full rounded-[10px] border border-slate-200 bg-white p-2 text-xs dark:border-slate-800 dark:bg-slate-900"
              />
            </div>
            <Select
              label="Trạng thái"
              value={active ? 'true' : 'false'}
              onChange={(e) => setActive(e.target.value === 'true')}
            >
              <option value="true">Đang hoạt động</option>
              <option value="false">Tạm tắt</option>
            </Select>
          </div>
        </form>
      </Modal>

      {/* Grant to multiple users Modal */}
      <Modal
        isOpen={isGrantOpen}
        onClose={() => setIsGrantOpen(false)}
        title="Cấp phiếu giảm giá cho từng khách hàng"
        description="Hệ thống sẽ tự sinh mã riêng cho mỗi khách hàng được chọn"
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setIsGrantOpen(false)} type="button">
              Hủy
            </Button>
            <Button onClick={handleGrantSubmit} disabled={submitting} type="submit">
              {submitting ? 'Đang cấp...' : `Cấp cho ${selectedUserIds.length} khách hàng`}
            </Button>
          </>
        }
      >
        <form onSubmit={handleGrantSubmit} className="space-y-4 text-xs">
          {/* User multi-select */}
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <label className="font-bold text-slate-700 dark:text-slate-200">
                1. Chọn khách hàng nhận phiếu ({selectedUserIds.length} đã chọn) *
              </label>
              <button
                type="button"
                onClick={() =>
                  setSelectedUserIds(
                    selectedUserIds.length === filteredGrantUsers.length
                      ? []
                      : filteredGrantUsers.map((u) => u.id)
                  )
                }
                className="text-blue-600 font-semibold hover:underline"
              >
                {selectedUserIds.length === filteredGrantUsers.length ? 'Bỏ chọn tất cả' : 'Chọn tất cả'}
              </button>
            </div>
            <input
              type="text"
              placeholder="Tìm nhanh khách hàng theo tên hoặc SĐT..."
              value={grantUserSearch}
              onChange={(e) => setGrantUserSearch(e.target.value)}
              className="w-full rounded-[10px] border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs dark:border-slate-800 dark:bg-slate-950"
            />
            <div className="max-h-36 overflow-y-auto rounded-[10px] border border-slate-200 divide-y divide-slate-100 dark:border-slate-800 dark:divide-slate-800">
              {filteredGrantUsers.map((u) => {
                const checked = selectedUserIds.includes(u.id);
                return (
                  <label
                    key={u.id}
                    className="flex items-center justify-between px-3 py-2 cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/40"
                  >
                    <div className="flex items-center gap-2">
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={() => toggleGrantUser(u.id)}
                      />
                      <span className="font-semibold text-slate-900 dark:text-slate-100">{u.fullname}</span>
                      <span className="text-slate-400">({u.phone_number})</span>
                    </div>
                    <span className="text-[10px] text-slate-400">{u.role?.name}</span>
                  </label>
                );
              })}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Input
              label="Tiền tố mã"
              placeholder="GIFT"
              value={grantPrefix}
              onChange={(e) => setGrantPrefix(e.target.value.toUpperCase())}
            />
            <div className="sm:col-span-2">
              <Input
                label="Tên chương trình *"
                value={grantName}
                onChange={(e) => setGrantName(e.target.value)}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <Select
              label="Loại giảm"
              value={grantIsPercent ? 'percent' : 'amount'}
              onChange={(e) => setGrantIsPercent(e.target.value === 'percent')}
            >
              <option value="amount">Tiền mặt (VND)</option>
              <option value="percent">Phần trăm (%)</option>
            </Select>
            <Input
              label={grantIsPercent ? 'Giá trị (%) *' : 'Số tiền giảm (VND) *'}
              type="number"
              value={grantDiscountAmount}
              onChange={(e) =>
                setGrantDiscountAmount(e.target.value === '' ? '' : Number(e.target.value))
              }
            />
            <Input
              label="Giảm tối đa (VND)"
              type="number"
              disabled={!grantIsPercent}
              value={grantMaxDiscount}
              onChange={(e) =>
                setGrantMaxDiscount(e.target.value === '' ? '' : Number(e.target.value))
              }
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <Select
              label="Phạm vi áp dụng"
              value={grantApplyToAll ? 'all' : 'product'}
              onChange={(e) => {
                const isAll = e.target.value === 'all';
                setGrantApplyToAll(isAll);
                if (!isAll) setGrantMinOrderValue(0);
              }}
            >
              <option value="all">Toàn bộ sản phẩm</option>
              <option value="product">1 sản phẩm cụ thể</option>
            </Select>
            {!grantApplyToAll ? (
              <Select
                label="Chọn sản phẩm *"
                value={grantProductId}
                onChange={(e) => setGrantProductId(e.target.value)}
              >
                {products.map((p) => (
                  <option key={p.id} value={p.id}>
                    #{p.id} - {p.name}
                  </option>
                ))}
              </Select>
            ) : (
              <Input
                label="Mức giá đơn tối thiểu (VND)"
                type="number"
                value={grantMinOrderValue}
                onChange={(e) =>
                  setGrantMinOrderValue(e.target.value === '' ? '' : Number(e.target.value))
                }
              />
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Bắt đầu từ
              </label>
              <input
                type="datetime-local"
                value={grantStartsAt}
                onChange={(e) => setGrantStartsAt(e.target.value)}
                className="w-full rounded-[10px] border border-slate-200 bg-white p-2 text-xs dark:border-slate-800 dark:bg-slate-900"
              />
            </div>
            <div>
              <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1">
                Hết hạn lúc
              </label>
              <input
                type="datetime-local"
                value={grantExpiresAt}
                onChange={(e) => setGrantExpiresAt(e.target.value)}
                className="w-full rounded-[10px] border border-slate-200 bg-white p-2 text-xs dark:border-slate-800 dark:bg-slate-900"
              />
            </div>
            <Input
              label="Số lượt dùng / người"
              type="number"
              value={grantUsageLimit}
              onChange={(e) =>
                setGrantUsageLimit(e.target.value === '' ? '' : Number(e.target.value))
              }
            />
          </div>
        </form>
      </Modal>

      {/* Confirm disable */}
      <ConfirmDialog
        isOpen={Boolean(deletingId)}
        onClose={() => setDeletingId(null)}
        onConfirm={() => {
          if (deletingId) {
            handleDeleteCoupon(deletingId);
            setDeletingId(null);
          }
        }}
        title="Vô hiệu hóa phiếu giảm giá"
        message="Phiếu giảm giá này sẽ chuyển sang trạng thái tạm tắt và khách hàng không thể áp dụng được nữa."
      />
    </div>
  );
};

