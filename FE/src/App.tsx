import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';

// Providers
import { UserProvider, CartProvider } from '@/context';

// Layouts
import { AdminLayout, ClientLayout } from '@/components/layout';

// Pages
import {
  HomePage,
  ProductListPage,
  ProductDetailPage,
  CartPage,
  CheckoutPage,
  OrderHistoryPage,
  ProfilePage,
  LoginPage,
  RegisterPage,
  ForgotPasswordPage,
  VnPayReturnPage,
  VnPaySandboxPage,
  PolicyPage,
  DashboardPage,
  ProductsPage,
  CategoriesPage,
  OrdersPage,
  CouponsPage,
  CustomersPage,
  AnalyticsPage,
  MessagesPage,
  SettingsPage,
} from '@/pages';

export const App: React.FC = () => {
  return (
    <UserProvider>
      <CartProvider>
        <Routes>
          {/* 1. CLIENT SHOP ROUTES */}
          <Route element={<ClientLayout />}>
            <Route path="/" element={<HomePage />} />
            <Route path="/products" element={<ProductListPage />} />
            <Route path="/products/:id" element={<ProductDetailPage />} />
            <Route path="/cart" element={<CartPage />} />
            <Route path="/checkout" element={<CheckoutPage />} />
            <Route path="/orders" element={<OrderHistoryPage />} />
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/payment/vnpay-return" element={<VnPayReturnPage />} />
            <Route path="/payment/vnpay-sandbox" element={<VnPaySandboxPage />} />
            <Route path="/policy" element={<PolicyPage />} />
          </Route>

          {/* 2. ADMIN PORTAL ROUTES */}
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<Navigate to="/admin/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="products" element={<ProductsPage />} />
            <Route path="categories" element={<CategoriesPage />} />
            <Route path="orders" element={<OrdersPage />} />
            <Route path="coupons" element={<CouponsPage />} />
            <Route path="customers" element={<CustomersPage />} />
            <Route path="users" element={<Navigate to="/admin/customers" replace />} />
            <Route path="analytics" element={<AnalyticsPage />} />
            <Route path="messages" element={<MessagesPage />} />
            <Route path="settings" element={<SettingsPage />} />
          </Route>

          {/* Fallback */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </CartProvider>
    </UserProvider>
  );
};

export default App;
