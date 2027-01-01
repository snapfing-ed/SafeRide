import { useState } from 'react';
import { Form, Input, Button, Checkbox, Card, Typography, Alert } from 'antd';
import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { apiClient } from '../../core/api/apiClient';
import type { ApiResponse } from '../../core/api/apiClient';
import { useAuthStore, type AuthUser } from '../../core/auth/authStore';

interface LoginFormValues {
  email: string;
  password: string;
  rememberMe: boolean;
}

// Matches AuthResponse.java exactly.
interface AuthResponsePayload {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  accessTokenExpiresIn: number;
  refreshTokenExpiresIn: number;
  user: AuthUser;
}

interface GoogleCredentialResponse { credential: string }
interface GoogleIdentityApi {
  initialize(options: { client_id: string; callback: (response: GoogleCredentialResponse) => void }): void;
  renderButton(element: HTMLElement, options: { theme: string; size: string; text: string; width: number }): void;
}
declare global { interface Window { google?: { accounts: { id: GoogleIdentityApi } } } }

export function LoginPage() {
  const navigate = useNavigate();
  const loginSuccess = useAuthStore((s) => s.loginSuccess);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const googleHost = useRef<HTMLDivElement>(null);
  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID as string | undefined;

  const finishGoogleLogin = async (credential: string) => {
    setError(null);
    setLoading(true);
    try {
      const response = await apiClient.post<ApiResponse<AuthResponsePayload>>('/auth/google', {
        credential,
        role: 'CUSTOMER',
      });
      const auth = response.data.data;
      if (auth.user.role !== 'ADMIN') {
        setError('This account does not have admin access.');
        return;
      }
      if (auth.user.suspended) {
        setError('This admin account has been suspended.');
        return;
      }
      loginSuccess(auth.accessToken, auth.refreshToken, auth.user, true);
      navigate('/', { replace: true });
    } catch (err: any) {
      setError(err?.response?.data?.error ?? err?.response?.data?.message ?? 'Google sign-in failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!googleClientId || !googleHost.current) return;
    let cancelled = false;
    const render = () => {
      if (cancelled || !googleHost.current || !window.google) return;
      window.google.accounts.id.initialize({
        client_id: googleClientId,
        callback: (response) => { void finishGoogleLogin(response.credential); },
      });
      window.google.accounts.id.renderButton(googleHost.current, {
        theme: 'outline', size: 'large', text: 'continue_with', width: Math.max(250, googleHost.current.clientWidth),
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
  }, [googleClientId]);

  const onFinish = async (values: LoginFormValues) => {
    setError(null);
    setLoading(true);
    try {
      const response = await apiClient.post<ApiResponse<AuthResponsePayload>>(
        '/auth/login',
        { email: values.email, password: values.password }
      );
      const auth = response.data.data;

      if (auth.user.role !== 'ADMIN') {
        setError('This account does not have admin access.');
        return;
      }
      if (auth.user.suspended) {
        setError('This admin account has been suspended.');
        return;
      }

      loginSuccess(auth.accessToken, auth.refreshToken, auth.user, values.rememberMe);
      navigate('/', { replace: true });
    } catch (err: any) {
      // ApiKeyFilter returns `error`, while controller exceptions are wrapped
      // with `message`; surface either response shape to the admin.
      const message = err?.response?.data?.error
        ?? err?.response?.data?.message
        ?? 'Login failed. Check your credentials and API configuration.';
      setError(message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-shell">
        <section className="login-intro">
          <div className="login-brand">
            <span className="login-brand__mark"><img src="/logo-icon.webp" alt="" /></span>
            <span>SafeRide <b>Admin</b></span>
          </div>
          <div className="login-intro__copy">
            <span className="login-kicker"><i /> OPERATIONS PORTAL</span>
            <Typography.Title level={1}>Every ride,<br /><span>safer together.</span></Typography.Title>
            <Typography.Paragraph>
              A clear view of the people, trips and safety work that keep SafeRide moving.
            </Typography.Paragraph>
          </div>
          <div className="login-intro__footer">
            <span className="login-orbit" aria-hidden="true"><i /><i /><i /></span>
            <div><strong>Local rides. Real people.</strong><small>Built for the SafeRide community.</small></div>
          </div>
        </section>

        <Card className="login-card" variant="borderless">
          <div className="login-card__heading">
            <span className="login-card__eyebrow">WELCOME BACK</span>
            <Typography.Title level={3}>Sign in to your account</Typography.Title>
            <Typography.Text type="secondary">Use your administrator credentials to continue.</Typography.Text>
          </div>

          {error && <Alert type="error" title={error} style={{ marginBottom: 20 }} showIcon />}

          <Form layout="vertical" onFinish={onFinish} initialValues={{ rememberMe: false }}>
            <Form.Item
              name="email"
              label="Email"
              rules={[{ required: true, message: 'Email is required' }, { type: 'email' }]}
            >
              <Input autoFocus autoComplete="username" />
            </Form.Item>

            <Form.Item
              name="password"
              label="Password"
              rules={[{ required: true, message: 'Password is required' }]}
            >
              <Input.Password autoComplete="current-password" />
            </Form.Item>

            <Form.Item name="rememberMe" valuePropName="checked">
              <Checkbox>Remember me</Checkbox>
            </Form.Item>

            <Form.Item>
              <Button type="primary" htmlType="submit" loading={loading} block>
                Log in
              </Button>
            </Form.Item>
          </Form>
          {googleClientId && <div ref={googleHost} style={{ display: 'flex', justifyContent: 'center', marginTop: 16 }} />}
          <div className="login-card__foot">Protected access <span>·</span> SafeRide operations</div>
        </Card>
      </div>
    </div>
  );
}

