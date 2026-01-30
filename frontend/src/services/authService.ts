import api from './api';
import { LoginRequest, RegisterRequest, AuthResponse } from '../types';

/**
 * Authentication service.
 * Handles user registration, login, logout, and token management.
 */

export const authService = {
  /**
   * Register a new user.
   */
  register: async (data: RegisterRequest): Promise<void> => {
    const response = await api.post('/auth/register', data);
    return response.data;
  },

  /**
   * Login user and store token.
   */
  login: async (data: LoginRequest): Promise<AuthResponse> => {
    const response = await api.post<AuthResponse>('/auth/login', data);
    const data_ = response.data;
    if (!data_?.token || !data_?.username || data_?.role == null) {
      throw new Error('Invalid login response from server');
    }
    // Normalize role: backend may send "USER" or "ROLE_USER"
    const role = String(data_.role).replace(/^ROLE_/i, '').toUpperCase();
    if (!['USER', 'MAKER', 'CHECKER'].includes(role)) {
      throw new Error('Invalid login response from server');
    }
    localStorage.setItem('token', data_.token);
    localStorage.setItem('username', data_.username);
    localStorage.setItem('role', role);
    return { ...data_, role };
  },

  /**
   * Logout user and clear storage.
   */
  logout: (): void => {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('role');
  },

  /**
   * Get stored token.
   */
  getToken: (): string | null => {
    return localStorage.getItem('token');
  },

  /**
   * Get stored username.
   */
  getUsername: (): string | null => {
    return localStorage.getItem('username');
  },

  /**
   * Get stored user role.
   */
  getRole: (): string | null => {
    return localStorage.getItem('role');
  },

  /**
   * Check if user is authenticated.
   */
  isAuthenticated: (): boolean => {
    return !!localStorage.getItem('token');
  },
};
