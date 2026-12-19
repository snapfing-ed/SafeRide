import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';
import { login } from '../api/auth';

export default function Login() {
  usePageMeta('Rider login', 'Sign in to manage your SafeRide rider profile, vehicles, and documents.');
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email, password);
      navigate('/rider/dashboard', { replace: true });
    } catch (err) {
      const raw = err instanceof Error ? err.message : '';
      const isInternalAuth = /api[\s_-]?key|401|403/i.test(raw);
      setError(
        isInternalAuth
          ? 'Invalid email or password.'
          : raw || 'Unable to sign in right now. Please try again.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <section className="page-head">
        <div className="container">
          <h1>Rider login</h1>
          <p className="lead">
            Sign in to check your verification status, manage your vehicle, or update your documents.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ maxWidth: 460 }}>
          <form onSubmit={handleSubmit} className="sr-form">
            {error && (
              <div role="alert" className="sr-form-error">
                {error}
              </div>
            )}

            <label className="sr-field">
              <span>Email address</span>
              <input
                type="email"
                required
                placeholder="you@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </label>

            <label className="sr-field">
              <span>Password</span>
              <input
                type="password"
                required
                placeholder="Your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </label>

            <button type="submit" disabled={submitting} className="sr-submit-btn">
              {submitting ? 'Signing in…' : 'Sign in'}
            </button>

            <p className="sr-hint">
              Don’t have a rider account yet? <Link to="/become-rider">Apply to ride</Link>.
            </p>
          </form>
        </div>
      </section>
    </>
  );
}
