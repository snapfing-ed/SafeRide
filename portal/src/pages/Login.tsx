import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';
import { clearAuth, login, loginWithGoogle } from '../api/auth';
import HeroBackdrop from '../components/HeroBackdrop';
import GoogleSignInButton from '../components/GoogleSignInButton';

interface LoginProps {
  heroImage?: string;
  heroImageAlt?: string;
}

export default function Login({ heroImage, heroImageAlt = 'SafeRide rider on the road' }: LoginProps) {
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

  const handleGoogleCredential = async (credential: string) => {
    setError(null);
    setSubmitting(true);
    try {
      const session = await loginWithGoogle(credential, 'RIDER');
      if (session.user.role !== 'RIDER' && session.user.role !== 'ADMIN') {
        clearAuth();
        setError('This account does not have rider access.');
        return;
      }
      navigate('/rider/dashboard', { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Google sign-in failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <section className="auth-hero auth-hero--login">
        {heroImage && <HeroBackdrop className="auth-hero__backdrop" source={heroImage} alt={heroImageAlt} />}
        <div className="container auth-hero__inner">
          <div className="auth-hero__story">
            <p className="eyebrow"><span className="eyebrow__dot" /> Welcome back</p>
            <h1>Good rides start with <span>good people.</span></h1>
            <p className="auth-hero__lead">Sign in to check your verification status, manage your vehicle, and keep your SafeRide profile up to date.</p>
          </div>

          <form onSubmit={handleSubmit} className="sr-form auth-panel auth-form">
            <h2>Rider login</h2>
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

            <div className="google-signin-divider">or</div>
            <GoogleSignInButton role="RIDER" onCredential={handleGoogleCredential} disabled={submitting} />

            <p className="sr-hint">
              Don’t have a rider account yet? <Link to="/become-a-rider">Apply to ride</Link>.
            </p>
          </form>
        </div>
      </section>
    </>
  );
}
