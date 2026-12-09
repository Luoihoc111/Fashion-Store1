import axios from 'axios';

export const API_BASE_URL =
  import.meta.env.VITE_API_URL || 'http://localhost:8090/api/v1';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

export const TOKEN_KEY = 'auth_token';
export const USER_KEY = 'fashion_user';
export const ADMIN_TOKEN_KEY = 'admin_auth_token';
export const ADMIN_USER_KEY = 'admin_fashion_user';

export function isAdminContext(requestUrl?: string): boolean {
  if (typeof window !== 'undefined' && window.location.pathname.startsWith('/admin')) {
    return true;
  }
  if (requestUrl && requestUrl.includes('/admin/')) {
    return true;
  }
  return false;
}

apiClient.interceptors.request.use(
  (config) => {
    const useAdmin = isAdminContext(config.url);
    const token = useAdmin
      ? localStorage.getItem(ADMIN_TOKEN_KEY) || localStorage.getItem(TOKEN_KEY)
      : localStorage.getItem(TOKEN_KEY);
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

apiClient.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      if (isAdminContext(error.config?.url)) {
        localStorage.removeItem(ADMIN_TOKEN_KEY);
        localStorage.removeItem(ADMIN_USER_KEY);
      } else {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
      }
    }
    return Promise.reject(error);
  }
);

export default apiClient;
