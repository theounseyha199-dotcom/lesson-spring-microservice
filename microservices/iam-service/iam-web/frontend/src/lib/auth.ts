export const IAM_ISSUER =
  (import.meta.env.VITE_IAM_ISSUER as string | undefined) || window.location.origin;
export const OAUTH_CLIENT_ID =
  (import.meta.env.VITE_OAUTH_CLIENT_ID as string | undefined) || 'iam-web';
export const OAUTH_REDIRECT_URI =
  (import.meta.env.VITE_OAUTH_REDIRECT_URI as string | undefined) || `${window.location.origin}/auth/callback`;
export const OAUTH_LOGOUT_URI =
  (import.meta.env.VITE_OAUTH_LOGOUT_URI as string | undefined) || `${window.location.origin}/login`;

const TOKEN_STORAGE_KEY = 'iam_web_tokens';
const PKCE_VERIFIER_KEY = 'iam_web_pkce_verifier';
const OAUTH_STATE_KEY = 'iam_web_oauth_state';

export interface StoredTokens {
  accessToken: string;
  refreshToken?: string;
  idToken?: string;
  expiresAt: number;
}

export interface DecodedAccessToken {
  sub: string;
  roles?: string[];
  permissions?: string[];
  authorities?: string[];
  scope?: string[] | string;
  exp?: number;
}

export interface WebSessionInfo {
  authenticated: boolean;
  isAdmin: boolean;
  csrfHeaderName: string;
  csrfParameterName: string;
  csrfToken: string;
  providers: string[];
}

function base64UrlEncode(bytes: Uint8Array): string {
  let str = '';
  for (const b of bytes) str += String.fromCharCode(b);
  return btoa(str).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

async function sha256Base64Url(input: string): Promise<string> {
  const data = new TextEncoder().encode(input);
  const digest = await crypto.subtle.digest('SHA-256', data);
  return base64UrlEncode(new Uint8Array(digest));
}

function randomString(byteLength = 32): string {
  const bytes = new Uint8Array(byteLength);
  crypto.getRandomValues(bytes);
  return base64UrlEncode(bytes);
}

export async function fetchWebSession(): Promise<WebSessionInfo> {
  const res = await fetch(`${IAM_ISSUER}/web-api/session`, {
    credentials: 'include',
    headers: { Accept: 'application/json' },
  });
  if (!res.ok) {
    return {
      authenticated: false,
      isAdmin: false,
      csrfHeaderName: 'X-CSRF-TOKEN',
      csrfParameterName: '_csrf',
      csrfToken: '',
      providers: ['google', 'github', 'facebook', 'telegram'],
    };
  }
  return (await res.json()) as WebSessionInfo;
}

export function getStoredTokens(): StoredTokens | null {
  try {
    const raw = sessionStorage.getItem(TOKEN_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as StoredTokens;
    if (!parsed.accessToken) return null;
    return parsed;
  } catch {
    return null;
  }
}

export function saveTokens(tokens: StoredTokens): void {
  sessionStorage.setItem(TOKEN_STORAGE_KEY, JSON.stringify(tokens));
}

export function clearTokens(): void {
  sessionStorage.removeItem(TOKEN_STORAGE_KEY);
  sessionStorage.removeItem(PKCE_VERIFIER_KEY);
  sessionStorage.removeItem(OAUTH_STATE_KEY);
}

export function decodeJwtPayload<T = DecodedAccessToken>(token: string): T | null {
  try {
    const parts = token.split('.');
    if (parts.length < 2) return null;
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    const json = atob(padded);
    return JSON.parse(json) as T;
  } catch {
    return null;
  }
}

export async function beginOAuthLogin(): Promise<void> {
  const verifier = randomString(48);
  const challenge = await sha256Base64Url(verifier);
  const state = randomString(24);
  sessionStorage.setItem(PKCE_VERIFIER_KEY, verifier);
  sessionStorage.setItem(OAUTH_STATE_KEY, state);

  const params = new URLSearchParams({
    response_type: 'code',
    client_id: OAUTH_CLIENT_ID,
    redirect_uri: OAUTH_REDIRECT_URI,
    scope: 'openid profile email phone address api.read api.write',
    state,
    code_challenge: challenge,
    code_challenge_method: 'S256',
  });
  window.location.assign(`${IAM_ISSUER}/oauth2/authorize?${params.toString()}`);
}

export async function exchangeCodeForTokens(code: string, returnedState: string | null): Promise<StoredTokens> {
  const expectedState = sessionStorage.getItem(OAUTH_STATE_KEY);
  const verifier = sessionStorage.getItem(PKCE_VERIFIER_KEY);
  if (!expectedState || expectedState !== returnedState || !verifier) {
    throw new Error('OAuth state or PKCE verifier mismatch. Please sign in again.');
  }

  const body = new URLSearchParams({
    grant_type: 'authorization_code',
    client_id: OAUTH_CLIENT_ID,
    code,
    redirect_uri: OAUTH_REDIRECT_URI,
    code_verifier: verifier,
  });

  const res = await fetch(`${IAM_ISSUER}/oauth2/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: body.toString(),
  });

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error_description || data.error || 'Token exchange failed');
  }

  const expiresIn = typeof data.expires_in === 'number' ? data.expires_in : 1800;
  const tokens: StoredTokens = {
    accessToken: data.access_token,
    refreshToken: data.refresh_token,
    idToken: data.id_token,
    expiresAt: Date.now() + expiresIn * 1000,
  };
  saveTokens(tokens);
  sessionStorage.removeItem(PKCE_VERIFIER_KEY);
  sessionStorage.removeItem(OAUTH_STATE_KEY);
  return tokens;
}

export async function refreshAccessToken(): Promise<StoredTokens | null> {
  const existing = getStoredTokens();
  if (!existing?.refreshToken) return null;

  const body = new URLSearchParams({
    grant_type: 'refresh_token',
    client_id: OAUTH_CLIENT_ID,
    refresh_token: existing.refreshToken,
  });

  const res = await fetch(`${IAM_ISSUER}/oauth2/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: body.toString(),
  });
  if (!res.ok) {
    clearTokens();
    return null;
  }
  const data = await res.json();
  const expiresIn = typeof data.expires_in === 'number' ? data.expires_in : 1800;
  const updated: StoredTokens = {
    accessToken: data.access_token,
    refreshToken: data.refresh_token || existing.refreshToken,
    idToken: data.id_token || existing.idToken,
    expiresAt: Date.now() + expiresIn * 1000,
  };
  saveTokens(updated);
  return updated;
}

export function buildOidcLogoutUrl(): string {
  const tokens = getStoredTokens();
  const params = new URLSearchParams({ post_logout_redirect_uri: OAUTH_LOGOUT_URI });
  if (tokens?.idToken) params.set('id_token_hint', tokens.idToken);
  return `${IAM_ISSUER}/connect/logout?${params.toString()}`;
}
