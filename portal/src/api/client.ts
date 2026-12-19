import { config } from '../config';

const API_KEY_HEADER = 'X-Api-Key';
const STORAGE_KEY = 'saferide_portal_auth';

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;

  constructor(message: string, status: number, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

interface Envelope {
  success?: boolean;
  message?: string;
  error?: string;
  data?: unknown;
}

interface StoredAuth {
  accessToken: string;
  refreshToken: string;
  user: { id: string; email: string; fullName: string; role: string };
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  token?: string;
  query?: Record<string, string>;
  timeoutMs?: number;
  _retried?: boolean;
}

function asFieldErrors(value: unknown): Record<string, string> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return {};
  const out: Record<string, string> = {};
  for (const [key, val] of Object.entries(value)) {
    if (typeof val === 'string') out[key] = val;
  }
  return out;
}

function fallbackMessage(status: number): string {
  if (status === 429) return 'Too many attempts. Please wait a minute and try again.';
  if (status === 401) return 'Your session expired. Please try again.';
  if (status === 403) return 'You do not have permission to do that.';
  if (status === 413) return 'That file is too large. Please use a smaller photo.';
  if (status >= 500) return 'Something went wrong on our side. Please try again shortly.';
  return `Request failed (${status}).`;
}

function buildMessage(status: number, json: Envelope | null, fieldErrors: Record<string, string>): string {
  if (status === 429 || status >= 500) return fallbackMessage(status);
  const joined = Object.values(fieldErrors).join(' ');
  return joined || json?.error || json?.message || fallbackMessage(status);
}

// Single-flight refresh: if multiple requests 401 at once, only one refresh call fires.
let refreshPromise: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const stored = JSON.parse(raw) as Partial<StoredAuth>;
    if (!stored.refreshToken) {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }

    const headers: Record<string, string> = {
      Accept: 'application/json',
      'Content-Type': 'application/json',
    };
    if (config.apiKey) headers[API_KEY_HEADER] = config.apiKey;

    const res = await fetch(`${config.apiBaseUrl}/auth/refresh`, {
      method: 'POST',
      headers,
      body: JSON.stringify({ refreshToken: stored.refreshToken }),
    });
    if (!res.ok) {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }

    const json = (await res.json()) as Envelope;
    const data = json?.data as Partial<StoredAuth> | undefined;
    if (!data?.accessToken) {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }

    const updated: StoredAuth = {
      accessToken: data.accessToken,
      refreshToken: data.refreshToken ?? stored.refreshToken,
      user: (data.user ?? stored.user) as StoredAuth['user'],
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));
    return updated.accessToken;
  } catch {
    localStorage.removeItem(STORAGE_KEY);
    return null;
  }
}

export async function request<T = unknown>(path: string, opts: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  // Only the auth and health endpoints are gated by the API key.
  if (config.apiKey && (path.startsWith('/auth') || path.startsWith('/health'))) {
    headers[API_KEY_HEADER] = config.apiKey;
  }
  if (opts.token) headers['Authorization'] = `Bearer ${opts.token}`;

  let body: BodyInit | undefined;
  if (opts.body instanceof FormData) {
    body = opts.body;
  } else if (opts.body !== undefined) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(opts.body);
  }

  const qs = opts.query ? `?${new URLSearchParams(opts.query).toString()}` : '';
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), opts.timeoutMs ?? 30_000);

  let res: Response;
  try {
    res = await fetch(`${config.apiBaseUrl}${path}${qs}`, {
      method: opts.method ?? 'GET',
      headers,
      body,
      signal: controller.signal,
    });
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw new ApiError('The request took too long. Check your connection and try again.', 0);
    }
    throw new ApiError('Cannot reach SafeRide servers. Check your internet connection and try again.', 0);
  } finally {
    clearTimeout(timer);
  }

  if (res.status === 401 && opts.token && !path.startsWith('/auth') && !opts._retried) {
    if (!refreshPromise) {
      refreshPromise = refreshAccessToken().finally(() => {
        refreshPromise = null;
      });
    }
    const newToken = await refreshPromise;
    if (newToken) {
      return request<T>(path, { ...opts, token: newToken, _retried: true });
    }
  }

  const text = await res.text();
  let json: Envelope | null = null;
  try {
    json = text ? (JSON.parse(text) as Envelope) : null;
  } catch {
    /* non-JSON body */
  }

  if (!res.ok) {
    const fieldErrors = asFieldErrors(json?.data);
    throw new ApiError(buildMessage(res.status, json, fieldErrors), res.status, fieldErrors);
  }

  return json?.data as T;
}