import axios from 'axios';
import { toast } from 'sonner';

/**
 * Axios instance configured for Finance Manager API.
 * 
 * Features:
 * - Base URL: http://localhost:8080/api
 * - Request interceptor: Attaches JWT token from localStorage
 * - Response interceptor: Handles 401 errors and shows error toasts
 */

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor - attach JWT token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// Response interceptor - handle errors
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuthRequest = error.config?.url?.includes('/auth/');

    if (error.response?.status === 401) {
      // For login/register failure: show message only, don't clear or redirect
      if (isAuthRequest) {
        const msg = error.response?.data?.message || 'Invalid username or password';
        toast.error(msg);
      } else {
        // Session expired on a protected request
        localStorage.removeItem('token');
        localStorage.removeItem('username');
        localStorage.removeItem('role');
        window.location.href = '/';
        toast.error('Session expired. Please login again.');
      }
    } else if (error.response?.status === 403) {
      // Forbidden - user doesn't have permission for this resource
      const msg = error.response?.data?.message || 'You do not have permission to access this resource';
      toast.error(msg);
    } else if (error.response?.status === 404) {
      // Don't show toast for 404 errors - let component handle empty state
    } else if (error.response?.data) {
      const data = error.response.data as { message?: string; errors?: Record<string, string> };
      if (data.errors && typeof data.errors === 'object') {
        const firstError = Object.values(data.errors)[0];
        toast.error(firstError || data.message || 'Validation failed');
      } else if (data.message) {
        toast.error(data.message);
      } else if (error.response?.status === 500) {
        toast.error('Something went wrong on the server. Please try again.');
      } else if (error.message !== 'canceled') {
        toast.error('An unexpected error occurred');
      }
    } else if (error.code === 'ERR_NETWORK' || !error.response) {
      toast.error('Cannot connect to server. Make sure the backend is running at http://localhost:8080');
    } else if (error.message !== 'canceled') {
      toast.error('An unexpected error occurred');
    }
    return Promise.reject(error);
  }
);

export default api;
