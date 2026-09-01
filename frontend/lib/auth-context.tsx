"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";
import { API_BASE_URL, ApiError } from "@/lib/api";

interface AuthUser {
  email: string;
  name?: string;
}

interface AuthContextValue {
  user: AuthUser | null;
  accessToken: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

const ACCESS_TOKEN_KEY = "projectflow.accessToken";
const REFRESH_TOKEN_KEY = "projectflow.refreshToken";
const USER_KEY = "projectflow.user";

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [accessToken, setAccessToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  // Hydrate from localStorage once on mount (client only).
  useEffect(() => {
    try {
      const storedToken = window.localStorage.getItem(ACCESS_TOKEN_KEY);
      const storedUser = window.localStorage.getItem(USER_KEY);
      if (storedToken) setAccessToken(storedToken);
      if (storedUser) setUser(JSON.parse(storedUser));
    } catch {
      // localStorage may be unavailable (private mode, SSR, etc.)
    } finally {
      setIsLoading(false);
    }
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const res = await fetch(`${API_BASE_URL}/api/auth/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password }),
    });

    if (!res.ok) {
      let message = "Login failed. Check your email and password.";
      try {
        const body = await res.json();
        message = body.message || body.error || message;
      } catch {
        // non-JSON error body, keep default message
      }
      throw new ApiError(message, res.status);
    }

    const data = await res.json();
    const access: string | undefined =
      data.accessToken ?? data.access_token ?? data.token;
    const refresh: string | undefined =
      data.refreshToken ?? data.refresh_token;
    const loggedInUser: AuthUser = {
      email: data.user?.email ?? email,
      name: data.user?.name ?? data.user?.fullName,
    };

    setAccessToken(access ?? null);
    setUser(loggedInUser);

    try {
      if (access) window.localStorage.setItem(ACCESS_TOKEN_KEY, access);
      if (refresh) window.localStorage.setItem(REFRESH_TOKEN_KEY, refresh);
      window.localStorage.setItem(USER_KEY, JSON.stringify(loggedInUser));
    } catch {
      // ignore storage failures, session still works in-memory
    }
  }, []);

  const logout = useCallback(() => {
    setAccessToken(null);
    setUser(null);
    try {
      window.localStorage.removeItem(ACCESS_TOKEN_KEY);
      window.localStorage.removeItem(REFRESH_TOKEN_KEY);
      window.localStorage.removeItem(USER_KEY);
    } catch {
      // ignore
    }
  }, []);

  return (
    <AuthContext.Provider
      value={{
        user,
        accessToken,
        isAuthenticated: Boolean(accessToken),
        isLoading,
        login,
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
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return ctx;
}
