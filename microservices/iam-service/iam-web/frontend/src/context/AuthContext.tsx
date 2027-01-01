import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  DecodedAccessToken,
  beginOAuthLogin,
  buildOidcLogoutUrl,
  clearTokens,
  decodeJwtPayload,
  exchangeCodeForTokens,
  fetchWebSession,
  getStoredTokens,
} from '../lib/auth';
import { apiFetch } from '../lib/api';
import type { UserProfile } from '../types';

interface AuthContextValue {
  loading: boolean;
  authenticated: boolean;
  user: UserProfile | null;
  roles: string[];
  permissions: Set<string>;
  isAdmin: boolean;
  hasPermission: (perm: string) => boolean;
  login: () => Promise<void>;
  logout: () => void;
  completeCallback: (code: string, state: string | null) => Promise<{ isAdmin: boolean }>;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

const PUBLIC_PATHS = ['/login', '/register', '/forgot-password', '/auth/callback', '/oauth2/consent', '/federation/complete'];

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [loading, setLoading] = useState(true);
  const [user, setUser] = useState<UserProfile | null>(null);
  const [claims, setClaims] = useState<DecodedAccessToken | null>(null);

  const loadSession = useCallback(async () => {
    const pathname = window.location.pathname;
    const tokens = getStoredTokens();
    if (!tokens) {
      // If user already signed in via Spring session (form or social login), silently obtain PKCE Bearer tokens.
      if (!PUBLIC_PATHS.some((p) => pathname.startsWith(p))) {
        try {
          const webSession = await fetchWebSession();
          if (webSession.authenticated) {
            await beginOAuthLogin();
            return;
          }
        } catch {
          // Fall through to unauthenticated state
        }
      }
      setUser(null);
      setClaims(null);
      setLoading(false);
      return;
    }

    const decoded = decodeJwtPayload<DecodedAccessToken>(tokens.accessToken);
    setClaims(decoded);
    try {
      const me = await apiFetch<UserProfile>('/api/me');
      setUser(me);
    } catch {
      clearTokens();
      setUser(null);
      setClaims(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadSession();
  }, [loadSession]);

  const roles = useMemo(() => {
    const fromClaims = claims?.roles ?? [];
    const fromUser = user?.roles?.map((r) => r.name) ?? [];
    return Array.from(new Set([...fromClaims, ...fromUser]));
  }, [claims, user]);

  const permissions = useMemo(() => new Set(claims?.permissions ?? []), [claims]);

  const isAdmin = useMemo(
    () =>
      roles.some((r) => r.toUpperCase() === 'ADMIN') ||
      (claims?.authorities ?? []).includes('ROLE_ADMIN'),
    [roles, claims]
  );

  const hasPermission = useCallback(
    (perm: string) => isAdmin || permissions.has(perm),
    [isAdmin, permissions]
  );

  const completeCallback = useCallback(async (code: string, state: string | null) => {
    const tokens = await exchangeCodeForTokens(code, state);
    const decoded = decodeJwtPayload<DecodedAccessToken>(tokens.accessToken);
    setClaims(decoded);
    const me = await apiFetch<UserProfile>('/api/me');
    setUser(me);
    const admin =
      (decoded?.roles ?? []).some((r) => r.toUpperCase() === 'ADMIN') ||
      (decoded?.authorities ?? []).includes('ROLE_ADMIN') ||
      me.roles.some((r) => r.name.toUpperCase() === 'ADMIN');
    return { isAdmin: admin };
  }, []);

  const logout = useCallback(() => {
    const url = buildOidcLogoutUrl();
    clearTokens();
    setUser(null);
    setClaims(null);
    window.location.assign(url);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      loading,
      authenticated: Boolean(user),
      user,
      roles,
      permissions,
      isAdmin,
      hasPermission,
      login: () => beginOAuthLogin(),
      logout,
      completeCallback,
      refreshProfile: loadSession,
    }),
    [loading, user, roles, permissions, isAdmin, hasPermission, logout, completeCallback, loadSession]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
