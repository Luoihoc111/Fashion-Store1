import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Phone, Lock, Eye, EyeOff, Zap } from 'lucide-react';
import { useUser } from '@/context';
import { authService, UserApiResponse } from '@/services';
import apiClient, { ADMIN_TOKEN_KEY, ADMIN_USER_KEY, TOKEN_KEY, USER_KEY } from '@/lib/axios';
import { toast } from '@/store';

export const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const { setUser } = useUser();
  const [phoneNumber, setPhoneNumber] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsLoading(true);
    try {
      const loginRes = await authService.login({
        phone_number: phoneNumber.replace(/\s+/g, ''),
        password,
      });

      let roleName = 'USER';
      try {
        const profile: UserApiResponse = await apiClient.get('/users/user/detail-self', {
          headers: { Authorization: `Bearer ${loginRes.token}` },
        });
        const rawRole = profile.role?.name?.toUpperCase() || 'USER';
        roleName =
          rawRole === 'ROLE_ADMIN' || rawRole === 'ADMIN'
            ? 'ADMIN'
            : rawRole === 'ROLE_MEMBER' || rawRole === 'ROLE_USER'
            ? 'USER'
            : rawRole.replace(/^ROLE_/, '');
      } catch {
        // Fallback to USER if profile fetch fails
      }

      const loggedUser = {
        id: loginRes.user_id,
        fullName: loginRes.user_name,
        phoneNumber: loginRes.phone_number,
        address: loginRes.address,
        role: roleName,
      };

      if (roleName === 'ADMIN') {
        localStorage.setItem(ADMIN_TOKEN_KEY, loginRes.token);
        localStorage.setItem(ADMIN_USER_KEY, JSON.stringify(loggedUser));
        if (!localStorage.getItem(TOKEN_KEY)) {
          localStorage.setItem(TOKEN_KEY, loginRes.token);
          localStorage.setItem(USER_KEY, JSON.stringify(loggedUser));
        }
      } else {
        localStorage.setItem(TOKEN_KEY, loginRes.token);
        localStorage.setItem(USER_KEY, JSON.stringify(loggedUser));
      }
      setUser(loggedUser);

      toast.success(loginRes.message || 'Đăng nhập thành công!');
      navigate(roleName === 'ADMIN' ? '/admin/dashboard' : '/');
    } catch (err: any) {
      const msg = err?.response?.data?.message || 'Số điện thoại hoặc mật khẩu không chính xác!';
      toast.error(msg);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-[80vh] flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md rounded-3xl border border-slate-200 bg-white p-8 shadow-xl space-y-6">
        <div className="text-center space-y-2">
          <div className="inline-flex h-12 w-12 items-center justify-center rounded-2xl bg-[#1a2744] text-white shadow-md">
            <Zap className="h-6 w-6 text-amber-400 fill-amber-400" />
          </div>
          <h2 className="text-2xl font-black text-slate-900">Đăng nhập tài khoản</h2>
          <p className="text-xs text-slate-400">Chào mừng bạn trở lại với FashionStore</p>
        </div>

        <form onSubmit={handleLogin} className="space-y-4 text-xs">
          <div>
            <label className="block font-semibold text-slate-700">Số điện thoại</label>
            <div className="relative mt-1">
              <Phone className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
              <input
                type="text"
                required
                value={phoneNumber}
                onChange={(e) => setPhoneNumber(e.target.value)}
                placeholder="0901234567"
                className="w-full rounded-xl border border-slate-200 p-2.5 pl-9 focus:border-blue-600 focus:outline-none"
              />
            </div>
          </div>

          <div>
            <div className="flex justify-between items-center">
              <label className="block font-semibold text-slate-700">Mật khẩu</label>
              <Link to="/forgot-password" className="text-blue-600 font-semibold hover:underline text-[11px]">
                Quên mật khẩu?
              </Link>
            </div>
            <div className="relative mt-1">
              <Lock className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
              <input
                type={showPassword ? 'text' : 'password'}
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full rounded-xl border border-slate-200 p-2.5 pl-9 pr-9 focus:border-blue-600 focus:outline-none"
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </div>

          <button
            type="submit"
            disabled={isLoading}
            className="w-full rounded-xl bg-blue-600 py-3 font-bold text-white shadow-xl hover:bg-blue-700 transition disabled:opacity-60"
          >
            {isLoading ? 'ĐANG ĐĂNG NHẬP...' : 'ĐĂNG NHẬP'}
          </button>
        </form>

        <div className="text-center text-xs text-slate-500 pt-2 border-t border-slate-100">
          Chưa có tài khoản?{' '}
          <Link to="/register" className="font-bold text-blue-600 hover:underline">
            Đăng ký ngay
          </Link>
        </div>
      </div>
    </div>
  );
};

