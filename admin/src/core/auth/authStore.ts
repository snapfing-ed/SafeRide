import { create } from 'zustand';
import { persist, createJSONStorage, type StateStorage } from 'zustand/middleware';

// Matches AuthResponse.UserInfo from AuthResponse.java exactly.
export interface AuthUser {
  id: string;
  email: string;
  fullName: string;
  role: 'ADMIN' | 'RIDER' | 'CUSTOMER';
  active: boolean;
  suspended: boolean;
}

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: AuthUser | null;
  rememberMe: boolean;
  isAuthenticated: boolean;
  setTokens: (accessToken: string, refreshToken: string) => void;
  loginSuccess: (accessToken: string, refreshToken: string, user: AuthUser, rememberMe: boolean) => void;
  logout: () => void;
}

// "Remember me" = persist to localStorage (survives browser restart).
// Otherwise use sessionStorage (cleared when the tab closes) — this is
// what makes "remember me" actually mean something rather than being
// a checkbox that does nothing.
const dynamicStorage: StateStorage = {
  getItem: (name) =>
    localStorage.getItem(name) ?? sessionStorage.getItem(name),
  setItem: (name, value) => {
    const rememberMe = JSON.parse(value)?.state?.rememberMe;
    if (rememberMe) {
      localStorage.setItem(name, value);
      sessionStorage.removeItem(name);
    } else {
      sessionStorage.setItem(name, value);
      localStorage.removeItem(name);
    }
  },
  removeItem: (name) => {
    localStorage.removeItem(name);
    sessionStorage.removeItem(name);
  },
};

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      refreshToken: null,
      user: null,
      rememberMe: false,
      isAuthenticated: false,

      setTokens: (accessToken, refreshToken) =>
        set({ accessToken, refreshToken }),

      loginSuccess: (accessToken, refreshToken, user, rememberMe) =>
        set({
          accessToken,
          refreshToken,
          user,
          rememberMe,
          isAuthenticated: true,
        }),

      logout: () =>
        set({
          accessToken: null,
          refreshToken: null,
          user: null,
          isAuthenticated: false,
        }),
    }),
    {
      name: 'saferide-admin-auth',
      storage: createJSONStorage(() => dynamicStorage),
      partialize: (state) => ({
        accessToken: state.accessToken,
        refreshToken: state.refreshToken,
        user: state.user,
        rememberMe: state.rememberMe,
        isAuthenticated: state.isAuthenticated,
      }),
    }
  )
);