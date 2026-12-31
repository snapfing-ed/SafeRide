import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';
import { request } from '../api/client';
import { endpoints } from '../api/endpoints';
import { normalizePhone } from '../lib/validation';
import HeroBackdrop from '../components/HeroBackdrop';
import GoogleSignInButton from '../components/GoogleSignInButton';
import { clearAuth, loginWithGoogle } from '../api/auth';

interface AuthData {
  accessToken: string;
  refreshToken: string;
  user: { id: string; email: string; fullName: string; role: string };
}

interface BecomeRiderProps {
  heroImage?: string;
  heroImageAlt?: string;
}

export default function BecomeRider({ heroImage, heroImageAlt = 'SafeRide rider on the road' }: BecomeRiderProps) {
  usePageMeta(
    'Become a rider',
    'Create your SafeRide rider account, then log in to submit your licence, vehicle, and documents.'
  );
  const navigate = useNavigate();

  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [created, setCreated] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);

    try {
      const auth = await request<AuthData>(endpoints.register, {
        method: 'POST',
        body: {
          firstName: firstName.trim(),
          lastName: lastName.trim() || undefined,
          email: email.trim(),
          password,
          phoneNumber: normalizePhone(phoneNumber),
          role: 'RIDER',
        },
      });

      if (!auth?.accessToken) {
        throw new Error('Account created, please log in to continue.');
      }

      setCreated(true);
      setTimeout(() => navigate('/login'), 1200);
    } catch (err) {
      const raw = err instanceof Error ? err.message : '';
      const isInternalAuth = /401|403|api key/i.test(raw);
      setError(
        isInternalAuth
          ? 'We could not process your registration right now. Please try again later or contact support.'
          : raw || 'Something went wrong while creating your account.'
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleGoogleCredential = async (credential: string) => {
    setError(null);
    setSubmitting(true);
    try {
      const auth = await loginWithGoogle(credential, 'RIDER');
      if (auth.user.role !== 'RIDER' && auth.user.role !== 'ADMIN') {
        clearAuth();
        setError('This account is not registered as a rider.');
        return;
      }
      navigate('/rider/dashboard', { replace: true });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Google sign-up failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      <section className="auth-hero auth-hero--register">
        {heroImage && <HeroBackdrop className="auth-hero__backdrop" source={heroImage} alt={heroImageAlt} />}
        <div className="container auth-hero__inner">
          <div className="auth-hero__story">
            <p className="eyebrow"><span className="eyebrow__dot" /> Join the SafeRide team</p>
            <h1>Ride and earn with <span>SafeRide</span></h1>
            <p className="auth-hero__lead">Create your account in a minute, then sign in to upload your licence, add your bike, and get verified.</p>
          </div>

          <div className="auth-panel">
            <h2>Become a rider</h2>

            {created ? (
              <div className="sr-success-panel">
                <h3>Account created</h3>
                <p className="sr-hint">
                  Redirecting you to sign in so you can complete your licence, vehicle, and document verification…
                </p>
                <Link to="/login" className="btn btn--primary">
                  Log in now
                </Link>
              </div>
            ) : (
              <form
                onSubmit={handleSubmit}
                className="sr-form auth-form"
              >
                {error && (
                  <div role="alert" className="sr-form-error">
                    {error}
                  </div>
                )}

                <div className="sr-field-row">
                  <label className="sr-field">
                    <span>First name *</span>
                    <input
                      type="text"
                      name="firstName"
                      required
                      placeholder="First name"
                      value={firstName}
                      onChange={(e) => setFirstName(e.target.value)}
                    />
                  </label>
                  <label className="sr-field">
                    <span>Last name</span>
                    <input
                      type="text"
                      name="lastName"
                      placeholder="Last name"
                      value={lastName}
                      onChange={(e) => setLastName(e.target.value)}
                    />
                  </label>
                </div>

                <label className="sr-field">
                  <span>Email address *</span>
                  <input
                    type="email"
                    name="email"
                    required
                    placeholder="Enter email address"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                  />
                </label>

                <label className="sr-field">
                  <span>Phone number *</span>
                  <input
                    type="tel"
                    name="phoneNumber"
                    required
                    placeholder="+260 97 000 0000"
                    value={phoneNumber}
                    onChange={(e) => setPhoneNumber(e.target.value)}
                  />
                </label>

                <label className="sr-field">
                  <span>Password *</span>
                  <input
                    type="password"
                    name="password"
                    required
                    minLength={8}
                    placeholder="Minimum 8 characters"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                  />
                </label>

                <p className="sr-hint auth-form__fineprint">
                  By registering, you agree to our <Link to="/terms">Terms</Link> and <Link to="/privacy">Privacy policy</Link>.
                </p>

                <button type="submit" disabled={submitting} className="btn btn--primary auth-form__submit">
                  {submitting ? 'Creating account…' : 'Register as a rider'}
                </button>

                <p className="sr-hint auth-form__center">or continue with Google</p>
                <GoogleSignInButton role="RIDER" onCredential={handleGoogleCredential} disabled={submitting} />

                <p className="sr-hint auth-form__center">
                  Already have an account?{' '}
                  <Link to="/login">
                    Log in
                  </Link>
                </p>
                <p className="sr-hint auth-form__center auth-form__small">
                  If you have multiple vehicles and riders, fleet owner registration is coming soon.
                </p>
              </form>
            )}
          </div>
        </div>
      </section>

      {/* Details moved below the registration section */}
      <section className="section">
        <div className="container approval-flow">
          <h2>How approval works</h2>
          <ol className="approval-flow__grid">
            <li>
              <strong>1. Create your account</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Register above with your name, email, and phone number.</p>
            </li>
            <li>
              <strong>2. Log in &amp; complete profile</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Add your driver&apos;s licence number, motorcycle details, and documents inside your Rider Portal.</p>
            </li>
            <li>
              <strong>3. Team review</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Our team reviews your submission and approves or updates your status.</p>
            </li>
            <li>
              <strong>4. Start riding</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Once approved, go online in the SafeRide rider app and track your trips and earnings online.</p>
            </li>
          </ol>
        </div>
      </section>
    </>
  );
}
