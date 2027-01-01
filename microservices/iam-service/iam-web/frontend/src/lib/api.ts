import { IAM_ISSUER, clearTokens, getStoredTokens, refreshAccessToken } from './auth';

export class ApiError extends Error {
  status: number;
  code?: string;
  fieldErrors?: { field: string; message: string }[];

  constructor(message: string, status: number, code?: string, fieldErrors?: { field: string; message: string }[]) {
    super(message);
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

async function getValidAccessToken(): Promise<string | null> {
  const tokens = getStoredTokens();
  if (!tokens) return null;
  if (tokens.expiresAt - Date.now() < 30_000 && tokens.refreshToken) {
    const refreshed = await refreshAccessToken();
    return refreshed?.accessToken ?? null;
  }
  return tokens.accessToken;
}

export async function apiFetch<T = void>(
  path: string,
  options: { method?: string; body?: unknown; auth?: boolean } = {}
): Promise<T> {
  const { method = 'GET', body, auth = true } = options;
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  if (auth) {
    const token = await getValidAccessToken();
    if (!token) throw new ApiError('Authentication required', 401, 'unauthorized');
    headers.Authorization = `Bearer ${token}`;
  }

  let res = await fetch(`${IAM_ISSUER}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401 && auth) {
    const refreshed = await refreshAccessToken();
    if (refreshed?.accessToken) {
      headers.Authorization = `Bearer ${refreshed.accessToken}`;
      res = await fetch(`${IAM_ISSUER}${path}`, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined,
      });
    } else {
      clearTokens();
    }
  }

  if (res.status === 204) return undefined as T;

  const contentType = res.headers.get('content-type') || '';
  const data = contentType.includes('json') ? await res.json().catch(() => null) : null;

  if (!res.ok) {
    const msg =
      data?.detail ||
      data?.title ||
      (Array.isArray(data?.errors) && data.errors[0]?.message) ||
      `Request failed (${res.status})`;
    throw new ApiError(msg, res.status, data?.code, data?.errors);
  }
  return data as T;
}
