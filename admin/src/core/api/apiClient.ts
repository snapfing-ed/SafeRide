import axios, { AxiosError } from 'axios';
import type { InternalAxiosRequestConfig } from 'axios';
import { useAuthStore } from '../auth/authStore';

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';
const API_KEY = import.meta.env.VITE_API_KEY; // same key as saferide.mobile.api-key

export const apiClient = axios.create({
  baseURL: `${BASE_URL}/api/v1`,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach JWT + API key on every request.
// X-Api-Key is only strictly required by the backend for /auth/** and
// /health/**, but sending it everywhere is harmless and avoids having to
// special-case requests.
apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const { accessToken } = useAuthStore.getState();
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  if (API_KEY) {
    config.headers['X-Api-Key'] = API_KEY;
  }
  return config;
});

// Single-flight refresh: if multiple requests 401 at once, only one
// refresh call fires; the rest wait on the same promise.
let refreshPromise: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const { refreshToken, setTokens, logout } = useAuthStore.getState();
  if (!refreshToken) {
    logout();
    return null;
  }
  try {
    const response = await axios.post(`${BASE_URL}/api/v1/auth/refresh`, {
      refreshToken,
    }, {
      headers: API_KEY ? { 'X-Api-Key': API_KEY } : {},
    });
    const data = response.data.data; // ApiResponse<AuthResponse>.data
    setTokens(data.accessToken, data.refreshToken);
    return data.accessToken;
  } catch {
    logout();
    return null;
  }
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retried?: boolean };
    const requestUrl = originalRequest?.url ?? '';
    const isAuthRequest = /^\/auth\/(login|register|refresh|google)(?:\?|$)/.test(requestUrl);

    // Login failures are about the submitted credentials or app API key. A
    // stale persisted refresh token must not trigger another auth request.
    if (error.response?.status === 401 && !isAuthRequest && !originalRequest._retried) {
      originalRequest._retried = true;

      if (!refreshPromise) {
        refreshPromise = refreshAccessToken().finally(() => {
          refreshPromise = null;
        });
      }

      const newToken = await refreshPromise;
      if (newToken) {
        originalRequest.headers.Authorization = `Bearer ${newToken}`;
        return apiClient(originalRequest);
      }
    }

    return Promise.reject(error);
  }
);

// Matches ApiResponse<T> from shared/dto/ApiResponse.java exactly.
export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  error?: string;
  timestamp: string;
}
