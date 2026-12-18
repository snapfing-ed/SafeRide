import { Link } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';

export default function Privacy() {
  usePageMeta('Privacy Policy', 'What personal information SafeRide collects, why, and who can see it.');

  return (
    <section className="section">
      <div className="container prose">
        <h1>Privacy Policy</h1>
        <p className="notice">Draft, last updated December 2026. This text is pending legal review before launch.</p>

        <h2>What we collect</h2>
        <ul className="plain-list">
          <li>Account details: your name, email address, phone number and password (stored securely).</li>
          <li>For riders: licence number, uploaded documents (licence, ID, permit) and vehicle details.</li>
          <li>During trips: pickup and drop-off locations, and live location of the rider while online or on a trip.</li>
          <li>Trip records, ratings and any complaints you submit.</li>
        </ul>

        <h2>Why we collect it</h2>
        <p>
          To verify riders, match customers with nearby riders, track trips, calculate fares, keep the platform safe and
          resolve complaints.
        </p>

        <h2>Who can see it</h2>
        <p>
          Customers see a rider’s name, vehicle and live location during a trip. Riders see a customer’s name and
          pickup details. Our admin team can see rider documents and trip records for verification and investigations.
          We may share information with authorities where the law requires it or to investigate a safety incident.
        </p>

        <h2>Keeping your information safe</h2>
        <p>
          We use access controls and encryption in transit. No system is perfectly secure, so please keep your login
          details private.
        </p>

        <h2>Your choices</h2>
        <p>
          You can ask us to correct or delete your information through the <Link to="/support">Support page</Link>.
          Some records may need to be kept for safety or legal reasons.
        </p>
      </div>
    </section>
  );
}