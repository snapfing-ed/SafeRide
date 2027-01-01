import { useEffect, useRef } from 'react';
import { config } from '../config';

interface GoogleCredentialResponse { credential: string }
interface GoogleIdentityApi {
  initialize(options: { client_id: string; callback: (response: GoogleCredentialResponse) => void }): void;
  renderButton(element: HTMLElement, options: { theme: string; size: string; text: string; width: number }): void;
}
declare global { interface Window { google?: { accounts: { id: GoogleIdentityApi } } } }

interface Props {
  role: 'CUSTOMER' | 'RIDER';
  onCredential: (credential: string) => void;
  disabled?: boolean;
}

export default function GoogleSignInButton({ role, onCredential, disabled = false }: Props) {
  const host = useRef<HTMLDivElement>(null);
  const callback = useRef(onCredential);
  callback.current = onCredential;

  useEffect(() => {
    if (!config.googleClientId || !host.current) return;
    let cancelled = false;
    const render = () => {
      if (cancelled || !host.current || !window.google) return;
      window.google.accounts.id.initialize({
        client_id: config.googleClientId,
        callback: (response) => callback.current(response.credential),
      });
      window.google.accounts.id.renderButton(host.current, {
        theme: 'outline', size: 'large', text: 'continue_with', width: Math.max(240, host.current.clientWidth),
      });
    };
    const existing = document.querySelector<HTMLScriptElement>('script[data-google-identity="true"]');
    if (window.google) render();
    else if (existing) existing.addEventListener('load', render, { once: true });
    else {
      const script = document.createElement('script');
      script.src = 'https://accounts.google.com/gsi/client';
      script.async = true;
      script.defer = true;
      script.dataset.googleIdentity = 'true';
      script.onload = render;
      document.head.appendChild(script);
    }
    return () => { cancelled = true; };
  }, [role]);

  if (!config.googleClientId) return null;
  return <div aria-disabled={disabled} style={disabled ? { pointerEvents: 'none', opacity: 0.6 } : undefined} ref={host} />;
}
