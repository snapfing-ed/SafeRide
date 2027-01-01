import { request } from './client';

export interface AuthUser {
  id: string;
  email: string;
  fullName: string;
  role: string;
}

export interface AuthSession {
  accessToken: string;
  refreshToken: string;
  user: AuthUser;
}

const STORAGE_KEY = 'saferide_portal_auth';

export function getStoredAuth(): AuthSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? (JSON.parse(raw) as AuthSession) : null;
  } catch {
    return null;
  }
}

export function saveAuth(session: AuthSession): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
}

export function clearAuth(): void {
  localStorage.removeItem(STORAGE_KEY);
}

export async function login(email: string, password: string): Promise<AuthSession> {
  const data = await request<AuthSession>('/auth/login', {
    method: 'POST',
    body: { email: email.trim(), password },
  });
  if (!data?.accessToken) {
    throw new Error('Login failed. Please check your credentials.');
  }
  saveAuth(data);
  return data;
}

export async function loginWithGoogle(credential: string, role: 'CUSTOMER' | 'RIDER'): Promise<AuthSession> {
  const data = await request<AuthSession>('/auth/google', {
    method: 'POST',
    body: { credential, role },
  });
  if (!data?.accessToken) throw new Error('Google sign-in could not be completed.');
  saveAuth(data);
  return data;
}
