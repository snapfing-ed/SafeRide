import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';
import { clearAuth, getStoredAuth } from '../api/auth';
import { request } from '../api/client';

interface RiderProfile {
  licenseNumber?: string;
  verificationStatus?: string;
  rejectionReason?: string | null;
  averageRating?: number;
  totalRides?: number;
}

interface Vehicle {
  id: string;
  plateNumber: string;
  make: string;
  model: string;
  year: number;
  color: string;
}

export default function RiderDashboard() {
  usePageMeta('Rider portal', 'Manage your SafeRide profile, verification status, and vehicles.');
  const navigate = useNavigate();
  const session = getStoredAuth();

  const [profile, setProfile] = useState<RiderProfile | null>(null);
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!session?.accessToken) {
      navigate('/login', { replace: true });
      return;
    }

    const token = session.accessToken;
    Promise.allSettled([
      request<RiderProfile>('/rider/profile', { token }),
      request<Vehicle[]>('/rider/vehicles', { token }),
    ])
      .then(([profileRes, vehiclesRes]) => {
        if (profileRes.status === 'fulfilled') setProfile(profileRes.value);
        if (vehiclesRes.status === 'fulfilled' && Array.isArray(vehiclesRes.value)) {
          setVehicles(vehiclesRes.value);
        }
        if (profileRes.status === 'rejected' && vehiclesRes.status === 'rejected') {
          setError('Could not load your rider details right now.');
        }
      })
      .finally(() => setLoading(false));
  }, [navigate, session?.accessToken]);

  const handleLogout = () => {
    clearAuth();
    navigate('/login', { replace: true });
  };

  if (!session) return null;

  const status = profile ? (profile.verificationStatus ?? 'PENDING') : 'PROFILE_INCOMPLETE';

  return (
    <>
      <section className="page-head">
        <div className="container" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', flexWrap: 'wrap', gap: 16 }}>
          <div>
            <h1>Welcome, {session.user.fullName || session.user.email}</h1>
            <p className="lead">
              Manage your SafeRide profile, vehicles, and verification status.
            </p>
          </div>
          <button type="button" onClick={handleLogout} className="sr-submit-btn" style={{ background: '#3f4941' }}>
            Sign out
          </button>
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '1.75rem' }}>
          {error && (
            <div role="alert" className="sr-form-error">
              {error}
            </div>
          )}

          {loading ? (
            <p className="sr-hint">Loading your dashboardâ€¦</p>
          ) : (
            <div className="sr-rider-layout" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '1.25rem' }}>
              <div className="sr-success-panel">
                <h3>Verification status</h3>
                <p style={{ fontSize: '1.25rem', fontWeight: 700, color: '#006139', margin: '0.25rem 0' }}>
                  {status}
                </p>
                {profile?.rejectionReason && (
                  <p className="sr-hint" style={{ color: '#93000a' }}>
                    Reason: {profile.rejectionReason}
                  </p>
                )}
                <p className="sr-hint" style={{ marginTop: 8 }}>
                  Licence: {profile?.licenseNumber || 'â€”'}
                </p>
              </div>

              <div className="sr-success-panel">
                <h3>Performance</h3>
                <p style={{ margin: '0.25rem 0' }}>
                  <strong>Total rides:</strong> {profile?.totalRides ?? 0}
                </p>
                <p style={{ margin: '0.25rem 0' }}>
                  <strong>Average rating:</strong> {(profile?.averageRating ?? 0).toFixed(2)}
                </p>
                <p className="sr-hint" style={{ marginTop: 8 }}>
                  Use the SafeRide mobile app to go online and accept live ride requests.
                </p>
              </div>

              <div className="sr-success-panel">
                <h3>Vehicles ({vehicles.length})</h3>
                {vehicles.length === 0 ? (
                  <p className="sr-hint">No vehicles registered yet.</p>
                ) : (
                  <ul className="plain-list" style={{ margin: 0 }}>
                    {vehicles.map((v) => (
                      <li key={v.id}>
                        <strong>{v.plateNumber}</strong> â€” {v.make} {v.model} ({v.year}, {v.color})
                      </li>
                    ))}
                  </ul>
                )}
                <p className="sr-hint" style={{ marginTop: 8 }}>
                  Fleet owner multi-vehicle management coming soon.
                </p>
              </div>
            </div>
          )}

          <p className="sr-hint">
            Need help with your account? <Link to="/support">Contact support</Link>.
          </p>
        </div>
      </section>
    </>
  );
}