// src/types/index.ts

export type ThemeMode = 'light' | 'dark' | 'system';

export type UserRole = 'ADMIN' | 'MANAGER' | 'STAFF' | 'USER';

export type ProductStatus = 'in_stock' | 'low_stock' | 'out_of_stock';

export interface Product {
  id: string;
  name: string;
  sku: string;
  category: string;
  subCategory?: string;
  brand?: string;
  gender?: 'MALE' | 'FEMALE' | 'UNISEX' | 'KIDS';
  price: number;
  originalPrice?: number;
  stock: number;
  status: ProductStatus;
  image: string;
  description: string;
  salesCount: number;
  rating: number;
  createdAt: string;
}

export interface Category {
  id: string;
  name: string;
  slug: string;
  description: string;
  productCount: number;
  status: 'active' | 'inactive';
  icon: string;
  image?: string;
  createdAt: string;
}

export type OrderStatus = 'pending' | 'processing' | 'shipped' | 'delivered' | 'cancelled';
export type PaymentStatus = 'paid' | 'unpaid' | 'refunded';
export type PaymentMethod = 'cod' | 'credit_card' | 'bank_transfer' | 'vnpay';

export interface OrderItem {
  id: string;
  productId: string;
  productName: string;
  productImage: string;
  price: number;
  quantity: number;
  size?: string;
  color?: string;
}

export interface Order {
  id: string;
  orderNumber: string;
  customerName: string;
  customerEmail: string;
  customerPhone: string;
  customerAddress: string;
  items: OrderItem[];
  subtotal: number;
  discount: number;
  shippingFee: number;
  total: number;
  status: OrderStatus;
  paymentStatus: PaymentStatus;
  paymentMethod: PaymentMethod;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

export type CustomerTier = 'Diamond' | 'Gold' | 'Silver' | 'Bronze';
export type CustomerStatus = 'active' | 'inactive' | 'blocked';

export interface Customer {
  id: string;
  name: string;
  email: string;
  phone: string;
  avatar: string;
  tier: CustomerTier;
  status: CustomerStatus;
  totalOrders: number;
  totalSpent: number;
  lastOrderDate: string;
  address: string;
  joinedAt: string;
}

export interface MessageItem {
  id: string;
  sender: 'customer' | 'admin';
  text: string;
  timestamp: string;
}

export interface Conversation {
  id: string;
  customerName: string;
  customerAvatar: string;
  customerEmail: string;
  lastMessage: string;
  lastMessageTime: string;
  unreadCount: number;
  online: boolean;
  messages: MessageItem[];
}

export interface DateFilterOption {
  label: string;
  value: '7d' | '30d' | '3m' | '12m';
}

export interface RevenueDataPoint {
  date: string;
  revenue: number;
  profit: number;
  orders: number;
}

export interface CategorySalesPoint {
  name: string;
  value: number;
  color: string;
}

export interface ToastMessage {
  id: string;
  type: 'success' | 'error' | 'info' | 'warning';
  title?: string;
  message: string;
  duration?: number;
}

export interface StoreSettings {
  storeName: string;
  supportEmail: string;
  phone: string;
  currency: 'VND' | 'USD';
  timezone: string;
  language: 'vi' | 'en';
  adminProfile: {
    name: string;
    email: string;
    role: string;
    avatar: string;
    bio: string;
  };
  security: {
    twoFactorEnabled: boolean;
    sessionTimeoutMinutes: number;
  };
  notifications: {
    orderAlerts: boolean;
    lowStockAlerts: boolean;
    customerRegistrationAlerts: boolean;
    dailyReportEmail: boolean;
  };
}

export interface ClientProductSize {
  id: number;
  name: string;
  color?: string;
  total: number;
}

export interface ClientProduct {
  id: string;
  name: string;
  sku: string;
  category: string;
  price: number;
  originalPrice: number;
  stock: number;
  status: 'active' | 'out_of_stock' | 'low_stock' | 'draft';
  thumbnail: string;
  variants: string;
  description?: string;
  images?: string[];
  sizes?: ClientProductSize[];
  color?: string;
  material?: string;
  brand?: string;
  subCategory?: string;
  gender?: 'MALE' | 'FEMALE' | 'UNISEX' | 'KIDS';
}

export interface ClientUser {
  id: string;
  name: string;
  email: string;
  phone: string;
  rank: 'DIAMOND' | 'GOLD' | 'SILVER' | 'BRONZE';
  points: number;
  totalSpent: number;
  totalOrders: number;
  status: 'active' | 'locked';
  avatar?: string;
  createdAt: string;
}

export interface ClientOrder {
  id: string;
  orderCode: string;
  customerName: string;
  customerPhone: string;
  itemsSummary: string;
  totalAmount: number;
  status: 'pending' | 'processing' | 'shipping' | 'completed' | 'cancelled';
  paymentStatus?: string;
  paymentGateway?: string;
  createdAt: string;
  paymentMethod: string;
  shippingAddress: string;
}
