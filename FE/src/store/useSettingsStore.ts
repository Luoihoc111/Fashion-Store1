import { create } from 'zustand';
import { StoreSettings } from '@/types';
import { toast } from './useToastStore';

const defaultSettings: StoreSettings = {
  storeName: 'FashionStore Luxury VN',
  supportEmail: 'support@fashionstore.vn',
  phone: '1900 6868',
  currency: 'VND',
  timezone: 'Asia/Ho_Chi_Minh (GMT+7)',
  language: 'vi',
  adminProfile: {
    name: 'Nguyễn Thành Long',
    email: 'admin@fashionstore.vn',
    role: 'Super Administrator',
    avatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200&auto=format&fit=crop&q=80',
    bio: 'Chuyên gia vận hành hệ thống bán lẻ & thời trang cao cấp.',
  },
  security: {
    twoFactorEnabled: true,
    sessionTimeoutMinutes: 30,
  },
  notifications: {
    orderAlerts: true,
    lowStockAlerts: true,
    customerRegistrationAlerts: false,
    dailyReportEmail: true,
  },
};

interface SettingsState {
  settings: StoreSettings;
  updateGeneralSettings: (data: Partial<Pick<StoreSettings, 'storeName' | 'supportEmail' | 'phone' | 'currency' | 'timezone'>>) => void;
  updateAdminProfile: (data: Partial<StoreSettings['adminProfile']>) => void;
  updateSecurity: (data: Partial<StoreSettings['security']>) => void;
  updateNotifications: (data: Partial<StoreSettings['notifications']>) => void;
}

export const useSettingsStore = create<SettingsState>((set) => ({
  settings: (() => {
    try {
      const saved = localStorage.getItem('store_settings');
      return saved ? JSON.parse(saved) : defaultSettings;
    } catch {
      return defaultSettings;
    }
  })(),

  updateGeneralSettings: (data) => {
    set((state) => {
      const updated = { ...state.settings, ...data };
      localStorage.setItem('store_settings', JSON.stringify(updated));
      return { settings: updated };
    });
    toast.success('Đã lưu cài đặt chung thành công!');
  },

  updateAdminProfile: (data) => {
    set((state) => {
      const updated = {
        ...state.settings,
        adminProfile: { ...state.settings.adminProfile, ...data },
      };
      localStorage.setItem('store_settings', JSON.stringify(updated));
      return { settings: updated };
    });
    toast.success('Đã cập nhật thông tin cá nhân!');
  },

  updateSecurity: (data) => {
    set((state) => {
      const updated = {
        ...state.settings,
        security: { ...state.settings.security, ...data },
      };
      localStorage.setItem('store_settings', JSON.stringify(updated));
      return { settings: updated };
    });
    toast.success('Cập nhật cấu hình bảo mật thành công!');
  },

  updateNotifications: (data) => {
    set((state) => {
      const updated = {
        ...state.settings,
        notifications: { ...state.settings.notifications, ...data },
      };
      localStorage.setItem('store_settings', JSON.stringify(updated));
      return { settings: updated };
    });
    toast.success('Đã lưu cấu hình thông báo!');
  },
}));

