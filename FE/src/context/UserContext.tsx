import React, { createContext, useContext, useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { authService } from '@/services';
import { ADMIN_TOKEN_KEY, ADMIN_USER_KEY, TOKEN_KEY, USER_KEY } from '@/lib/axios';

export interface UserInfo {
  id: number | string;
  fullName: string;
  phoneNumber: string;
  email?: string;
  address?: string;
  role?: string; // 'ADMIN' | 'USER'
  rank?: string;
  points?: number;
}

interface UserContextValue {
  user: UserInfo | null;
  setUser: (user: UserInfo | null) => void;
  logout: () => void;
  isAdmin: boolean;
}

const UserContext = createContext<UserContextValue | undefined>(undefined);

const normalizeRoleName = (rawRole?: string): string => {
  const upper = (rawRole || 'USER').toUpperCase();
  if (upper === 'ROLE_ADMIN' || upper === 'ADMIN') return 'ADMIN';
  if (upper === 'ROLE_MEMBER' || upper === 'ROLE_USER' || upper === 'USER') return 'USER';
  return upper.replace(/^ROLE_/, '');
};

const readStoredUser = (isAdminPath: boolean): UserInfo | null => {
  try {
    const key = isAdminPath ? ADMIN_USER_KEY : USER_KEY;
    const saved = localStorage.getItem(key) || (isAdminPath ? localStorage.getItem(USER_KEY) : null);
    return saved ? JSON.parse(saved) : null;
  } catch {
    return null;
  }
};

export const UserProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const location = useLocation();
  const isAdminRoute = location.pathname.startsWith('/admin');

  const [user, setUserState] = useState<UserInfo | null>(() => readStoredUser(isAdminRoute));

  useEffect(() => {
    setUserState(readStoredUser(isAdminRoute));
    const token = isAdminRoute
      ? localStorage.getItem(ADMIN_TOKEN_KEY) || localStorage.getItem(TOKEN_KEY)
      : localStorage.getItem(TOKEN_KEY);
    if (!token) return;

    const targetUserKey = isAdminRoute ? ADMIN_USER_KEY : USER_KEY;
    const targetTokenKey = isAdminRoute ? ADMIN_TOKEN_KEY : TOKEN_KEY;

    authService
      .getProfile()
      .then((res) => {
        const synced: UserInfo = {
          id: res.id,
          fullName: res.fullname,
          phoneNumber: res.phone_number,
          address: res.address,
          role: normalizeRoleName(res.role?.name),
        };
        setUserState(synced);
        localStorage.setItem(targetUserKey, JSON.stringify(synced));
      })
      .catch(() => {
        localStorage.removeItem(targetTokenKey);
        localStorage.removeItem(targetUserKey);
        setUserState(null);
      });
  }, [isAdminRoute]);

  const setUser = (u: UserInfo | null) => {
    setUserState(u);
    const userKey = isAdminRoute ? ADMIN_USER_KEY : USER_KEY;
    if (u) {
      localStorage.setItem(userKey, JSON.stringify(u));
    } else {
      localStorage.removeItem(userKey);
    }
  };

  const logout = () => {
    if (isAdminRoute) {
      localStorage.removeItem(ADMIN_TOKEN_KEY);
      localStorage.removeItem(ADMIN_USER_KEY);
    } else {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    }
    setUserState(null);
  };

  const isAdmin = normalizeRoleName(user?.role) === 'ADMIN';

  return (
    <UserContext.Provider value={{ user, setUser, logout, isAdmin }}>
      {children}
    </UserContext.Provider>
  );
};

export const useUser = (): UserContextValue => {
  const ctx = useContext(UserContext);
  if (!ctx) throw new Error('useUser must be used within UserProvider');
  return ctx;
};

