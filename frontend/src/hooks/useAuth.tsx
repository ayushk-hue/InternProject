import React, { createContext, useContext, useState, useEffect, ReactNode } from 'react';
import { authService } from '../services/authService';
import { AuthResponse, LoginRequest, RegisterRequest } from '../types';

interface AuthContextType {
  isAuthenticated: boolean;
  username: string | null;
  role: string | null;
  login: (data: LoginRequest) => Promise<void>;
  register: (data: RegisterRequest) => Promise<void>;
  logout: () => void;
  loading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return context;
};

export const AuthProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [username, setUsername] = useState<string | null>(null);
  const [role, setRole] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = authService.getToken();
    const storedUsername = authService.getUsername();
    const rawRole = authService.getRole();
    const storedRole = (rawRole || '').replace(/^ROLE_/i, '').toUpperCase() || null;

    if (token && storedUsername && storedRole && ['USER', 'MAKER', 'CHECKER'].includes(storedRole)) {
      setIsAuthenticated(true);
      setUsername(storedUsername);
      setRole(storedRole);
    }
    setLoading(false);
  }, []);

  const login = async (data: LoginRequest) => {
    const response: AuthResponse = await authService.login(data);
    setIsAuthenticated(true);
    setUsername(response.username);
    setRole(response.role);
  };

  const register = async (data: RegisterRequest) => {
    await authService.register(data);
  };

  const logout = () => {
    authService.logout();
    setIsAuthenticated(false);
    setUsername(null);
    setRole(null);
  };

  return (
    <AuthContext.Provider
      value={{ isAuthenticated, username, role, login, register, logout, loading }}
    >
      {children}
    </AuthContext.Provider>
  );
};
