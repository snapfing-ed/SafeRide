import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';
import { clearAuth, getStoredAuth } from '../api/auth';
import { documentTypes } from '../api/endpoints';
import {
  addRiderVehicle,
  fetchRiderProfile,
  fetchRiderVehicles,
  registerRiderProfile,
  uploadRiderDocument,
  type RiderProfile,
  type Vehicle,
} from '../api/rider';

export default function RiderDashboard() {
  usePageMeta('Rider portal', 'Manage your SafeRide profile, verification status, and vehicles.');
  const navigate = useNavigate();
  const session = getStoredAuth();

  const [profile, setProfile] = useState<RiderProfile | null>(null);
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Onboarding form state
  const [showOnboarding, setShowOnboarding] = useState(false);
  const [licenseNumber, setLicenseNumber] = useState('');
  const [plateNumber, setPlateNumber] = useState('');
  const [make, setMake] = useState('');
  const [model, setModel] = useState('');
  const [year, setYear] = useState(String(new Date().getFullYear()));
  const [color, setColor] = useState('');
  const [driverLicense, setDriverLicense] = useState<File | null>(null);
  const [nationalId, setNationalId] = useState<File | null>(null);
  const [vehiclePermit, setVehiclePermit] = useState<File | null>(null);

  const [submitting, setSubmitting] = useState(false);
  const [submitStep, setSubmitStep] = useState<string | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submitSuccess, setSubmitSuccess] = useState<string | null>(null);

  const loadDashboard = useCallback(async () => {
    const token = getStoredAuth()?.accessToken;
    if (!token) {
      navigate('/login', { replace: true });
      return;
    }

    setLoading(true);
    setError(null);
    const [profileRes, vehiclesRes] = await Promise.allSettled([
      fetchRiderProfile(token),
      fetchRiderVehicles(token),
    ]);

    if (profileRes.status === 'fulfilled') {
      setProfile(profileRes.value);
      if (profileRes.value?.licenseNumber) {
        setLicenseNumber(profileRes.value.licenseNumber);
      }
    }
    if (vehiclesRes.status === 'fulfilled' && Array.isArray(vehiclesRes.value)) {
      setVehicles(vehiclesRes.value);
    }
    if (profileRes.status === 'rejected' && vehiclesRes.status === 'rejected') {
      setError('Could not load your rider details right now.');
    }
    setLoading(false);
  }, [navigate]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const handleLogout = () => {
    clearAuth();
    navigate('/login', { replace: true });
  };

  const handleOnboardingSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const token = getStoredAuth()?.accessToken;
    if (!token) {
      navigate('/login', { replace: true });
      return;
    }

    setSubmitError(null);
    setSubmitSuccess(null);

    const needsLicense = !profile?.licenseNumber?.trim();
    const needsVehicle = vehicles.length === 0;

    if (needsLicense && !licenseNumber.trim()) {
      setSubmitError('Please enter your driver’s licence number.');
      return;
    }
    if (needsVehicle && (!plateNumber.trim() || !make.trim() || !model.trim() || !color.trim())) {
      setSubmitError('Please fill in all vehicle details.');
      return;
    }
    if (!driverLicense) {
      setSubmitError('Please upload your driver’s licence document.');
      return;
    }

    setSubmitting(true);
    try {
      if (needsLicense) {
        setSubmitStep('Saving your licence details…');
        await registerRiderProfile(token, licenseNumber.trim());
      }

      if (needsVehicle) {
        setSubmitStep('Saving your vehicle details…');
        await addRiderVehicle(token, {
          plateNumber: plateNumber.trim(),
          make: make.trim(),
          model: model.trim(),
          year: Number(year) || new Date().getFullYear(),
          color: color.trim(),
        });
      }

      setSubmitStep('Uploading your documents…');
      await uploadRiderDocument(token, documentTypes.driverLicense, driverLicense);
      if (nationalId) {
        await uploadRiderDocument(token, documentTypes.nationalId, nationalId);
      }
      if (vehiclePermit) {
        await uploadRiderDocument(token, documentTypes.vehiclePermit, vehiclePermit);
      }

      setSubmitSuccess('Onboarding details submitted! Your application is now under review.');
      setShowOnboarding(false);
      await loadDashboard();
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Could not submit your onboarding details.';
      setSubmitError(msg);
    } finally {
      setSubmitStep(null);
      setSubmitting(false);
    }
  };

  if (!session) return null;

  const status = profile ? (profile.verificationStatus ?? 'PENDING') : 'PROFILE_INCOMPLETE';
  const needsOnboarding =
    status === 'ONBOARDING' ||
    status === 'PROFILE_INCOMPLETE';

  return (
    <>
      <section className="page-head rider-dashboard-head">
        <div
          className="container rider-dashboard-head__inner"
        >
          <div>
            <h1>Welcome, {session.user.fullName || session.user.email}</h1>
            <p className="lead">
              Manage your SafeRide profile, vehicles, and verification status.
            </p>
          </div>
          <button
            type="button"
            onClick={handleLogout}
            className="btn btn--ghost rider-dashboard-signout"
          >
            Sign out
          </button>
        </div>
      </section>

      <section className="section">
        <div className="container rider-dashboard-content">
          {error && (
            <div role="alert" className="sr-form-error">
              {error}
            </div>
          )}

          {submitSuccess && (
            <div className="rider-dashboard-notice" role="status">
              <strong>{submitSuccess}</strong>
            </div>
          )}

          {!loading && status === 'BASIC_PENDING' && (
            <div className="rider-dashboard-notice" role="status">
              <strong>Your rider account is awaiting initial approval.</strong>
              <span> We’ll let you know when you can continue onboarding.</span>
            </div>
          )}

          {!loading && needsOnboarding && (
            <div
              className="rider-onboarding card"
            >
              <div
                className="rider-onboarding__heading"
              >
                <div>
                  <h3>Complete your onboarding</h3>
                  <p className="sr-hint">
                    Submit your driver&apos;s licence, vehicle details, and verification documents so our team can approve your account.
                  </p>
                </div>
                <button
                  type="button"
                  className="btn btn--primary"
                  onClick={() => setShowOnboarding((prev) => !prev)}
                >
                  {showOnboarding ? 'Hide form' : 'Complete onboarding'}
                </button>
              </div>

              {showOnboarding && (
                <form
                  onSubmit={handleOnboardingSubmit}
                  className="sr-form rider-onboarding__form"
                >
                  {submitError && (
                    <div role="alert" className="sr-form-error">
                      {submitError}
                    </div>
                  )}

                  {!profile?.licenseNumber?.trim() && (
                    <label className="sr-field">
                      <span>Driver&apos;s licence number *</span>
                      <input
                        type="text"
                        required
                        placeholder="e.g. DL-123456"
                        value={licenseNumber}
                        onChange={(e) => setLicenseNumber(e.target.value)}
                      />
                    </label>
                  )}

                  {vehicles.length === 0 && (
                    <>
                  <h4>Vehicle details</h4>
                      <div className="sr-field-row">
                        <label className="sr-field">
                          <span>Plate number *</span>
                          <input
                            type="text"
                            required
                            placeholder="e.g. BAA 1234"
                            value={plateNumber}
                            onChange={(e) => setPlateNumber(e.target.value)}
                          />
                        </label>
                        <label className="sr-field">
                          <span>Make *</span>
                          <input
                            type="text"
                            required
                            placeholder="e.g. Honda"
                            value={make}
                            onChange={(e) => setMake(e.target.value)}
                          />
                        </label>
                      </div>
                      <div className="sr-field-row">
                        <label className="sr-field">
                          <span>Model *</span>
                          <input
                            type="text"
                            required
                            placeholder="e.g. Ace 125"
                            value={model}
                            onChange={(e) => setModel(e.target.value)}
                          />
                        </label>
                        <label className="sr-field">
                          <span>Year *</span>
                          <input
                            type="number"
                            required
                            min={1990}
                            max={new Date().getFullYear() + 1}
                            value={year}
                            onChange={(e) => setYear(e.target.value)}
                          />
                        </label>
                        <label className="sr-field">
                          <span>Color *</span>
                          <input
                            type="text"
                            required
                            placeholder="e.g. Red"
                            value={color}
                            onChange={(e) => setColor(e.target.value)}
                          />
                        </label>
                      </div>
                    </>
                  )}

                  <h4>Documents</h4>
                  <label className="sr-field">
                    <span>Driver&apos;s licence (JPG, PNG, WEBP, PDF) *</span>
                    <input
                      type="file"
                      required
                      accept="image/jpeg,image/png,image/webp,application/pdf"
                      onChange={(e) => setDriverLicense(e.target.files?.[0] ?? null)}
                    />
                  </label>
                  <label className="sr-field">
                    <span>National ID (optional)</span>
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp,application/pdf"
                      onChange={(e) => setNationalId(e.target.files?.[0] ?? null)}
                    />
                  </label>
                  <label className="sr-field">
                    <span>Vehicle permit (optional)</span>
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp,application/pdf"
                      onChange={(e) => setVehiclePermit(e.target.files?.[0] ?? null)}
                    />
                  </label>

                  <button type="submit" disabled={submitting} className="btn btn--primary">
                    {submitting ? (submitStep ?? 'Submitting…') : 'Submit onboarding details'}
                  </button>
                </form>
              )}
            </div>
          )}

          {loading ? (
            <p className="sr-hint">Loading your dashboard…</p>
          ) : (
            <div
              className="rider-dashboard-grid"
            >
              <div className="card rider-dashboard-card">
                <h3>Verification status</h3>
                <p
                    className={`rider-status rider-status--${status.toLowerCase().replaceAll('_', '-')}`}
                >
                  {status}
                </p>
                {profile?.rejectionReason && (
                  <p className="sr-hint" style={{ color: '#93000a' }}>
                    Reason: {profile.rejectionReason}
                  </p>
                )}
                <p className="sr-hint" style={{ marginTop: 8 }}>
                  Licence: {profile?.licenseNumber || '—'}
                </p>
              </div>

              <div className="card rider-dashboard-card">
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

              <div className="card rider-dashboard-card">
                <h3>Vehicles ({vehicles.length})</h3>
                {vehicles.length === 0 ? (
                  <p className="sr-hint">No vehicles registered yet.</p>
                ) : (
                  <ul className="plain-list" style={{ margin: 0 }}>
                    {vehicles.map((v) => (
                      <li key={v.id}>
                        <strong>{v.plateNumber}</strong> — {v.make} {v.model} ({v.year}, {v.color})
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
