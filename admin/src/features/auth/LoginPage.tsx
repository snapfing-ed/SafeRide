import { useState } from 'react';
import { Form, Input, Button, Checkbox, Card, Typography, Alert } from 'antd';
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

export function LoginPage() {
  const navigate = useNavigate();
  const loginSuccess = useAuthStore((s) => s.loginSuccess);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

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
          <div className="login-card__foot">Protected access <span>·</span> SafeRide operations</div>
        </Card>
      </div>
    </div>
  );
}

