import React, { useState } from 'react';
import { useSettingsStore } from '@/store/useSettingsStore';
import { useThemeStore } from '@/store/useThemeStore';
import { Button } from '@/components/common/Button';
import { Input } from '@/components/common/Input';
import { Select } from '@/components/common/Select';
import { toast } from '@/store/useToastStore';
import {
  Store,
  User,
  Shield,
  Bell,
  Palette,
  Check,
  Sun,
  Moon,
  Save,
} from 'lucide-react';

type SettingsTab = 'general' | 'profile' | 'security' | 'notifications' | 'appearance';

export const SettingsPage: React.FC = () => {
  const {
    settings,
    updateGeneralSettings,
    updateAdminProfile,
    updateSecurity,
    updateNotifications,
  } = useSettingsStore();

  const { theme, setTheme } = useThemeStore();

  const [activeTab, setActiveTab] = useState<SettingsTab>('general');

  // General Form
  const [storeName, setStoreName] = useState(settings.storeName);
  const [supportEmail, setSupportEmail] = useState(settings.supportEmail);
  const [phone, setPhone] = useState(settings.phone);
  const [currency, setCurrency] = useState(settings.currency);
  const [timezone, setTimezone] = useState(settings.timezone);

  // Profile Form
  const [adminName, setAdminName] = useState(settings.adminProfile.name);
  const [adminEmail, setAdminEmail] = useState(settings.adminProfile.email);
  const [adminAvatar, setAdminAvatar] = useState(settings.adminProfile.avatar);
  const [adminBio, setAdminBio] = useState(settings.adminProfile.bio);

  // Security Form
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [twoFactor, setTwoFactor] = useState(settings.security.twoFactorEnabled);

  // Notifications Form
  const [orderAlerts, setOrderAlerts] = useState(settings.notifications.orderAlerts);
  const [lowStockAlerts, setLowStockAlerts] = useState(settings.notifications.lowStockAlerts);
  const [dailyReportEmail, setDailyReportEmail] = useState(
    settings.notifications.dailyReportEmail
  );

  const tabs: { id: SettingsTab; label: string; icon: React.ReactNode }[] = [
    { id: 'general', label: 'Cài đặt chung', icon: <Store className="h-4 w-4" /> },
    { id: 'profile', label: 'Hồ sơ cá nhân', icon: <User className="h-4 w-4" /> },
    { id: 'security', label: 'Bảo mật & Mật khẩu', icon: <Shield className="h-4 w-4" /> },
    { id: 'notifications', label: 'Thông báo & Email', icon: <Bell className="h-4 w-4" /> },
    { id: 'appearance', label: 'Giao diện & Theme', icon: <Palette className="h-4 w-4" /> },
  ];

  const handleSaveGeneral = (e: React.FormEvent) => {
    e.preventDefault();
    updateGeneralSettings({ storeName, supportEmail, phone, currency, timezone });
  };

  const handleSaveProfile = (e: React.FormEvent) => {
    e.preventDefault();
    updateAdminProfile({
      name: adminName,
      email: adminEmail,
      avatar: adminAvatar,
      bio: adminBio,
    });
  };

  const handleSaveSecurity = (e: React.FormEvent) => {
    e.preventDefault();
    if (newPassword) {
      if (newPassword.length < 6) {
        toast.error('Mật khẩu mới phải có ít nhất 6 ký tự!');
        return;
      }
      if (newPassword !== confirmPassword) {
        toast.error('Mật khẩu xác nhận không trùng khớp!');
        return;
      }
    }
    updateSecurity({ twoFactorEnabled: twoFactor });
    setCurrentPassword('');
    setNewPassword('');
    setConfirmPassword('');
  };

  const handleSaveNotifications = (e: React.FormEvent) => {
    e.preventDefault();
    updateNotifications({
      orderAlerts,
      lowStockAlerts,
      dailyReportEmail,
    });
  };

  return (
    <div className="space-y-6">
      {/* Title */}
      <div>
        <h2 className="text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">
          Cài đặt hệ thống
        </h2>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
          Tùy chỉnh thông tin thương hiệu, phân quyền tài khoản và cấu hình hệ thống
        </p>
      </div>

      {/* Tabs navigation */}
      <div className="flex border-b border-slate-200 dark:border-slate-800 overflow-x-auto space-x-2">
        {tabs.map((tab) => (
          <button
            key={tab.id}
            onClick={() => setActiveTab(tab.id)}
            className={`flex items-center gap-2 px-4 py-2.5 text-xs font-bold border-b-2 transition whitespace-nowrap ${
              activeTab === tab.id
                ? 'border-blue-600 text-blue-600 dark:text-blue-400'
                : 'border-transparent text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
            }`}
          >
            {tab.icon}
            <span>{tab.label}</span>
          </button>
        ))}
      </div>

      {/* Tab Contents */}
      <div className="rounded-[14px] border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900 max-w-3xl">
        {/* Tab 1: General */}
        {activeTab === 'general' && (
          <form onSubmit={handleSaveGeneral} className="space-y-4">
            <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 pb-2 border-b border-slate-100 dark:border-slate-800">
              Thông tin cửa hàng
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Tên thương hiệu / Cửa hàng *"
                value={storeName}
                onChange={(e) => setStoreName(e.target.value)}
              />
              <Input
                label="Email hỗ trợ CSKH *"
                type="email"
                value={supportEmail}
                onChange={(e) => setSupportEmail(e.target.value)}
              />
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Input
                label="Hotline tư vấn"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
              />
              <Select
                label="Đơn vị tiền tệ"
                value={currency}
                onChange={(e) => setCurrency(e.target.value as 'VND' | 'USD')}
              >
                <option value="VND">VND (Việt Nam Đồng)</option>
                <option value="USD">USD (Đô la Mỹ)</option>
              </Select>
              <Input
                label="Múi giờ hệ thống"
                value={timezone}
                onChange={(e) => setTimezone(e.target.value)}
              />
            </div>
            <div className="pt-3">
              <Button type="submit" leftIcon={<Save className="h-4 w-4" />}>
                Lưu cấu hình chung
              </Button>
            </div>
          </form>
        )}

        {/* Tab 2: Profile */}
        {activeTab === 'profile' && (
          <form onSubmit={handleSaveProfile} className="space-y-4">
            <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 pb-2 border-b border-slate-100 dark:border-slate-800">
              Hồ sơ Quản trị viên
            </h3>
            <div className="flex items-center gap-4 py-2">
              <img
                src={adminAvatar}
                alt="Avatar"
                className="h-16 w-16 rounded-full object-cover ring-2 ring-blue-500"
              />
              <div className="flex-1">
                <Input
                  label="Link ảnh đại diện (URL)"
                  value={adminAvatar}
                  onChange={(e) => setAdminAvatar(e.target.value)}
                />
              </div>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Input
                label="Họ và tên *"
                value={adminName}
                onChange={(e) => setAdminName(e.target.value)}
              />
              <Input
                label="Email tài khoản *"
                type="email"
                value={adminEmail}
                onChange={(e) => setAdminEmail(e.target.value)}
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
                Tiểu sử & Ghi chú chức vụ
              </label>
              <textarea
                rows={3}
                value={adminBio}
                onChange={(e) => setAdminBio(e.target.value)}
                className="w-full rounded-[11px] border border-slate-200 bg-white p-3 text-xs text-slate-900 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-100 focus:border-blue-500 focus:outline-none"
              />
            </div>
            <div className="pt-3">
              <Button type="submit" leftIcon={<Save className="h-4 w-4" />}>
                Cập nhật thông tin cá nhân
              </Button>
            </div>
          </form>
        )}

        {/* Tab 3: Security */}
        {activeTab === 'security' && (
          <form onSubmit={handleSaveSecurity} className="space-y-4">
            <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 pb-2 border-b border-slate-100 dark:border-slate-800">
              Đổi mật khẩu & Bảo mật 2 lớp
            </h3>
            <div className="space-y-3 max-w-md">
              <Input
                label="Mật khẩu hiện tại"
                type="password"
                placeholder="••••••••"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
              />
              <Input
                label="Mật khẩu mới (tối thiểu 6 ký tự)"
                type="password"
                placeholder="••••••••"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
              />
              <Input
                label="Xác nhận mật khẩu mới"
                type="password"
                placeholder="••••••••"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
              />
            </div>

            <div className="pt-3 border-t border-slate-100 dark:border-slate-800">
              <label className="flex items-center gap-3 cursor-pointer">
                <input
                  type="checkbox"
                  checked={twoFactor}
                  onChange={(e) => setTwoFactor(e.target.checked)}
                  className="rounded border-slate-300 text-blue-600 focus:ring-blue-500 h-4 w-4"
                />
                <div>
                  <span className="text-xs font-bold text-slate-800 dark:text-slate-200 block">
                    Kích hoạt xác thực 2 bước (2FA via Authenticator App)
                  </span>
                  <span className="text-[11px] text-slate-400">
                    Bảo vệ tài khoản an toàn hơn mỗi lần đăng nhập
                  </span>
                </div>
              </label>
            </div>

            <div className="pt-3">
              <Button type="submit" leftIcon={<Save className="h-4 w-4" />}>
                Lưu cài đặt bảo mật
              </Button>
            </div>
          </form>
        )}

        {/* Tab 4: Notifications */}
        {activeTab === 'notifications' && (
          <form onSubmit={handleSaveNotifications} className="space-y-4">
            <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 pb-2 border-b border-slate-100 dark:border-slate-800">
              Cấu hình thông báo quản trị
            </h3>
            <div className="space-y-3">
              <label className="flex items-center gap-3 p-3 rounded-[11px] border border-slate-100 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/40 cursor-pointer">
                <input
                  type="checkbox"
                  checked={orderAlerts}
                  onChange={(e) => setOrderAlerts(e.target.checked)}
                  className="rounded border-slate-300 text-blue-600 focus:ring-blue-500 h-4 w-4"
                />
                <div>
                  <span className="text-xs font-bold text-slate-800 dark:text-slate-200 block">
                    Thông báo khi có đơn hàng mới phát sinh
                  </span>
                  <span className="text-[11px] text-slate-400">
                    Gửi push notification lên màn hình admin tức thì
                  </span>
                </div>
              </label>

              <label className="flex items-center gap-3 p-3 rounded-[11px] border border-slate-100 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/40 cursor-pointer">
                <input
                  type="checkbox"
                  checked={lowStockAlerts}
                  onChange={(e) => setLowStockAlerts(e.target.checked)}
                  className="rounded border-slate-300 text-blue-600 focus:ring-blue-500 h-4 w-4"
                />
                <div>
                  <span className="text-xs font-bold text-slate-800 dark:text-slate-200 block">
                    Cảnh báo tồn kho sản phẩm xuống mức nguy cấp (≤ 10 chiếc)
                  </span>
                  <span className="text-[11px] text-slate-400">
                    Giúp bạn kịp thời nhập thêm hàng bổ sung
                  </span>
                </div>
              </label>

              <label className="flex items-center gap-3 p-3 rounded-[11px] border border-slate-100 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/40 cursor-pointer">
                <input
                  type="checkbox"
                  checked={dailyReportEmail}
                  onChange={(e) => setDailyReportEmail(e.target.checked)}
                  className="rounded border-slate-300 text-blue-600 focus:ring-blue-500 h-4 w-4"
                />
                <div>
                  <span className="text-xs font-bold text-slate-800 dark:text-slate-200 block">
                    Email báo cáo tóm tắt doanh số hàng ngày vào 22:00
                  </span>
                  <span className="text-[11px] text-slate-400">
                    Bao gồm tổng đơn, doanh thu và các vấn đề cần lưu ý
                  </span>
                </div>
              </label>
            </div>

            <div className="pt-3">
              <Button type="submit" leftIcon={<Save className="h-4 w-4" />}>
                Lưu cấu hình thông báo
              </Button>
            </div>
          </form>
        )}

        {/* Tab 5: Appearance */}
        {activeTab === 'appearance' && (
          <div className="space-y-5">
            <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100 pb-2 border-b border-slate-100 dark:border-slate-800">
              Chủ đề giao diện (Theme Mode)
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Lựa chọn chế độ hiển thị phù hợp với thị giác làm việc của bạn
            </p>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
              {/* Light Mode Option */}
              <div
                onClick={() => {
                  setTheme('light');
                  toast.success('Đã chuyển sang giao diện Sáng');
                }}
                className={`p-4 rounded-[12px] border-2 cursor-pointer transition ${
                  theme === 'light'
                    ? 'border-blue-600 bg-blue-50/40 dark:bg-blue-950/20'
                    : 'border-slate-200 dark:border-slate-800 hover:border-slate-300'
                }`}
              >
                <div className="flex items-center justify-between mb-3">
                  <div className="flex items-center gap-2">
                    <Sun className="h-5 w-5 text-amber-500" />
                    <span className="text-xs font-bold text-slate-900 dark:text-slate-100">
                      Giao diện Sáng (Light)
                    </span>
                  </div>
                  {theme === 'light' && (
                    <span className="flex h-5 w-5 items-center justify-center rounded-full bg-blue-600 text-white">
                      <Check className="h-3 w-3" />
                    </span>
                  )}
                </div>
                <div className="h-20 rounded-[8px] bg-slate-100 border border-slate-200 p-2 flex gap-2">
                  <div className="w-1/4 h-full bg-white rounded-[4px]" />
                  <div className="flex-1 h-full bg-white rounded-[4px]" />
                </div>
              </div>

              {/* Dark Mode Option */}
              <div
                onClick={() => {
                  setTheme('dark');
                  toast.success('Đã chuyển sang giao diện Tối');
                }}
                className={`p-4 rounded-[12px] border-2 cursor-pointer transition ${
                  theme === 'dark'
                    ? 'border-blue-600 bg-blue-50/40 dark:bg-blue-950/20'
                    : 'border-slate-200 dark:border-slate-800 hover:border-slate-300'
                }`}
              >
                <div className="flex items-center justify-between mb-3">
                  <div className="flex items-center gap-2">
                    <Moon className="h-5 w-5 text-blue-400" />
                    <span className="text-xs font-bold text-slate-900 dark:text-slate-100">
                      Giao diện Tối (Dark)
                    </span>
                  </div>
                  {theme === 'dark' && (
                    <span className="flex h-5 w-5 items-center justify-center rounded-full bg-blue-600 text-white">
                      <Check className="h-3 w-3" />
                    </span>
                  )}
                </div>
                <div className="h-20 rounded-[8px] bg-slate-900 border border-slate-800 p-2 flex gap-2">
                  <div className="w-1/4 h-full bg-slate-800 rounded-[4px]" />
                  <div className="flex-1 h-full bg-slate-800 rounded-[4px]" />
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

