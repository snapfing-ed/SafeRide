import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';
import { request } from '../api/client';
import { endpoints } from '../api/endpoints';
import { normalizePhone } from '../lib/validation';

interface AuthData {
  accessToken: string;
  refreshToken: string;
  user: { id: string; email: string; fullName: string; role: string };
}

export default function BecomeRider() {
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

  return (
    <>
      {/* Top hero + clean Bolt-style registration card */}
      <section
        style={{
          background: 'linear-gradient(135deg, #0b1c30 0%, #006139 100%)',
          color: '#ffffff',
          padding: '3.5rem 0',
        }}
      >
        <div
          className="container"
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))',
            gap: '2.5rem',
            alignItems: 'center',
          }}
        >
          <div>
            <h1 style={{ fontSize: 'clamp(2rem, 4vw, 3rem)', lineHeight: 1.1, margin: '0 0 1rem' }}>
              Ride and earn with SafeRide
            </h1>
            <p style={{ fontSize: '1.1rem', opacity: 0.9, maxWidth: 460, margin: 0 }}>
              Create your account in a minute, then sign in to upload your licence, add your bike, and get verified.
            </p>
          </div>

          <div
            style={{
              background: '#ffffff',
              color: '#0b1c30',
              borderRadius: 16,
              padding: '2rem',
              boxShadow: '0 18px 40px rgba(0, 0, 0, 0.22)',
              maxWidth: 440,
              width: '100%',
              justifySelf: 'center',
            }}
          >
            <h2 style={{ margin: '0 0 1.25rem', fontSize: '1.5rem' }}>Become a rider</h2>

            {created ? (
              <div className="sr-success-panel">
                <h3>Account created</h3>
                <p className="sr-hint">
                  Redirecting you to sign in so you can complete your licence, vehicle, and document verification…
                </p>
                <Link to="/login" className="sr-submit-btn" style={{ display: 'inline-block', marginTop: 10 }}>
                  Log in now
                </Link>
              </div>
            ) : (
              <form onSubmit={handleSubmit} className="sr-form" style={{ padding: 0, boxShadow: 'none', border: 'none' }}>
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

                <p className="sr-hint" style={{ fontSize: '0.8rem', margin: '0.25rem 0 0.5rem' }}>
                  By registering, you agree to our <Link to="/terms">Terms</Link> and <Link to="/privacy">Privacy policy</Link>.
                </p>

                <button type="submit" disabled={submitting} className="sr-submit-btn" style={{ width: '100%' }}>
                  {submitting ? 'Creating account…' : 'Register as a rider'}
                </button>

                <p className="sr-hint" style={{ textAlign: 'center', marginTop: '0.9rem' }}>
                  Already have an account?{' '}
                  <Link to="/login" style={{ color: '#006139', fontWeight: 600 }}>
                    Log in
                  </Link>
                </p>
                <p className="sr-hint" style={{ textAlign: 'center', marginTop: '0.25rem', fontSize: '0.85rem' }}>
                  If you have multiple vehicles and riders, fleet owner registration is coming soon.
                </p>
              </form>
            )}
          </div>
        </div>
      </section>

      {/* Details moved below the registration section */}
      <section className="section">
        <div className="container" style={{ maxWidth: 960 }}>
          <h2>How approval works</h2>
          <ol className="plain-list" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '1.25rem', padding: 0, listStyle: 'none' }}>
            <li className="sr-success-panel">
              <strong>1. Create your account</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Register above with your name, email, and phone number.</p>
            </li>
            <li className="sr-success-panel">
              <strong>2. Log in &amp; complete profile</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Add your driver&apos;s licence number, motorcycle details, and documents inside your Rider Portal.</p>
            </li>
            <li className="sr-success-panel">
              <strong>3. Team review</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Our team reviews your submission and approves or updates your status.</p>
            </li>
            <li className="sr-success-panel">
              <strong>4. Start riding</strong>
              <p className="sr-hint" style={{ marginTop: 6 }}>Once approved, go online in the SafeRide rider app and track your trips and earnings online.</p>
            </li>
          </ol>
        </div>
      </section>
    </>
  );
}
