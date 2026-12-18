import { Link } from 'react-router-dom';
import DownloadButtons from '../components/DownloadButtons';
import { usePageMeta } from '../lib/usePageMeta';

const tips = [
  'Check that the rider and the motorbike match what you see in the app before you get on.',
  'Keep the app open during your trip so your journey is tracked live.',
  'Wear a helmet and ask the rider to slow down if you feel unsafe.',
  'Rate your rider afterwards, and report anything that worried you through Support.',
];

export default function RideWithSafeRide() {
  usePageMeta('Ride with SafeRide', 'How to book a trip with a verified SafeRide motorbike rider and stay safe on the road.');

  return (
    <>
      <section className="page-head">
        <div className="container">
          <h1>Ride with SafeRide</h1>
          <p className="lead">Book a verified rider from your phone and follow your trip from pickup to drop-off.</p>
          <DownloadButtons />
        </div>
      </section>

      <section className="section">
        <div className="container grid grid--2">
          <div>
            <h2>Booking a trip</h2>
            <ol className="plain-list">
              <li>Create a customer account in the app.</li>
              <li>Enter your pickup point and destination to see your estimated fare.</li>
              <li>Pick a verified rider from those nearby.</li>
              <li>Track your rider live until you arrive, then rate the trip.</li>
            </ol>
          </div>
          <div>
            <h2>Staying safe</h2>
            <ul className="plain-list">
              {tips.map((t) => (
                <li key={t}>{t}</li>
              ))}
            </ul>
          </div>
        </div>
      </section>

      <section className="section section--tint">
        <div className="container">
          <h2>Why only verified riders?</h2>
          <p className="lead">
            Every SafeRide rider has submitted their licence and vehicle details for review, and riders who are
            suspended or rejected cannot take trips. Want to ride for us? <Link to="/become-a-rider">Apply here</Link>.
          </p>
        </div>
      </section>
    </>
  );
}