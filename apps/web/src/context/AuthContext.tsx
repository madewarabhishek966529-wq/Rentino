import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { apiFetch, API_BASE } from '../lib/api';

export type Role = 'CUSTOMER' | 'OWNER' | 'ADMIN';

export interface User {
  id: string;
  fullName: string;
  email: string;
  roles: Role[];
}

interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: User;
}

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  isAuthenticated: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (fullName: string, email: string, password: string) => Promise<void>;
  refreshUser: () => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState<boolean>(!!localStorage.getItem('rentigo_token'));

  const refreshUser = useCallback(async () => {
    const token = localStorage.getItem('rentigo_token');
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const me = await apiFetch<User>('/users/me');
      setUser(me);
    } catch {
      localStorage.removeItem('rentigo_token');
      localStorage.removeItem('rentigo_refresh_token');
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const login = async (email: string, password: string) => {
    const data = await apiFetch<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    localStorage.setItem('rentigo_token', data.accessToken);
    localStorage.setItem('rentigo_refresh_token', data.refreshToken);
    setUser(data.user);
  };

  const register = async (fullName: string, email: string, password: string) => {
    await apiFetch<void>('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ fullName, email, password }),
    });
  };

  const logout = () => {
    const token = localStorage.getItem('rentigo_token');
    // Best-effort server-side token revocation (fire-and-forget)
    if (token) {
      fetch(`${API_BASE}/auth/logout`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
      }).catch(() => { /* ignore network errors */ });
    }
    localStorage.removeItem('rentigo_token');
    localStorage.removeItem('rentigo_refresh_token');
    setUser(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: !!user,
        login,
        register,
        refreshUser,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
