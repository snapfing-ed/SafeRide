import { Link } from 'react-router-dom';
import DownloadButtons from '../components/DownloadButtons';
import { usePageMeta } from '../lib/usePageMeta';

const pillars = [
  {
    title: 'Verified riders only',
    body: 'Every rider submits a driver’s licence and vehicle details, and our team reviews them before the rider can take a single trip.',
  },
  {
    title: 'Live trip tracking',
    body: 'Follow your rider on the map from pickup to drop-off, so you always know where you are and who you are riding with.',
  },
  {
    title: 'Accountability built in',
    body: 'Trips are logged and riders are traceable, which makes it easier to resolve complaints and act on unsafe behaviour.',
  },
];

const steps = [
  { title: 'Set your pickup', body: 'Enter where you are and where you are going.' },
  { title: 'Choose a verified rider', body: 'See verified riders nearby and pick the one you want.' },
  { title: 'Track your ride', body: 'Watch your rider arrive and follow the trip live.' },
  { title: 'Rate your rider', body: 'Your feedback keeps the community accountable.' },
];

export default function Home() {
  usePageMeta('', 'SafeRide connects you with licensed, verified motorbike riders, with live trip tracking and accountability built in.');

  return (
    <>
      <section className="hero">
        <div className="container hero__inner">
          <p className="eyebrow">Launching first in Mansa</p>
          <h1>Motorbike rides you can trust.</h1>
          <p className="lead">
            SafeRide only lists licensed riders whose documents our team has checked, so you know who you are riding
            with before you get on.
          </p>
          <DownloadButtons />
          <p>
            <Link to="/become-a-rider">Are you a rider? Apply to join &rarr;</Link>
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <h2>Built around safety</h2>
          <div className="grid grid--3">
            {pillars.map((p) => (
              <article key={p.title} className="card">
                <h3>{p.title}</h3>
                <p>{p.body}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="section section--tint">
        <div className="container">
          <h2>How it works</h2>
          <ol className="steps">
            {steps.map((s, i) => (
              <li key={s.title} className="step">
                <span className="step__num">{i + 1}</span>
                <div>
                  <h3>{s.title}</h3>
                  <p>{s.body}</p>
                </div>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="section">
        <div className="container cta">
          <div>
            <h2>Ride with SafeRide as a rider</h2>
            <p className="lead">
              Get verified, earn the trust of customers, and get recognised as a professional. Register, upload your
              documents and go online once you are approved.
            </p>
          </div>
          <Link to="/become-a-rider" className="btn btn--primary">
            Become a rider
          </Link>
        </div>
      </section>
    </>
  );
}