const env = import.meta.env;

function str(value: unknown, fallback = ''): string {
  return typeof value === 'string' && value.trim() ? value.trim() : fallback;
}

export const config = {
  apiBaseUrl: str(env.VITE_API_BASE_URL, 'http://localhost:8080/api/v1').replace(/\/+$/, ''),
  // Shipped in the browser bundle: an app identifier, NOT a secret.
  apiKey: str(env.VITE_API_KEY),
  googleClientId: str(env.VITE_GOOGLE_CLIENT_ID),
  siteUrl: str(env.VITE_SITE_URL),
  playStoreUrl: str(env.VITE_PLAY_STORE_URL),
  apkUrl: str(env.VITE_APK_URL),
  supportEmail: str(env.VITE_SUPPORT_EMAIL),
  supportPhone: str(env.VITE_SUPPORT_PHONE),
} as const;
