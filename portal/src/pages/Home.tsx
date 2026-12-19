import { Link } from 'react-router-dom';
import DownloadButtons from '../components/DownloadButtons';
import { usePageMeta } from '../lib/usePageMeta';

const services = [
  {
    number: '01',
    title: 'Book a ride',
    description: 'Get moving around Mansa with a licensed, verified motorbike rider.',
    action: 'Explore rides',
    to: '/#ride-info',
    icon: 'ride',
  },
  {
    number: '02',
    title: 'Ride with us',
    description: 'Build your business with a platform that puts rider verification first.',
    action: 'Apply to ride',
    to: '/become-a-rider',
    icon: 'helmet',
  },
  {
    number: '03',
    title: 'Get support',
    description: 'Find answers or get help with your SafeRide account and trips.',
    action: 'Visit support',
    to: '/support',
    icon: 'support',
  },
];

const safetyPoints = [
  'We review rider licences and vehicle details before approval. Suspended or rejected riders cannot take trips.',
  'Before you get on, check that the rider and motorbike match the details in the app.',
  'Keep the app open during your trip so you can follow it live.',
  'Wear a helmet and ask your rider to slow down if you feel unsafe.',
  'Rate your rider afterwards and report any concerns through Support.',
  'Trip records and feedback help us keep the service accountable.',
];

function ServiceIcon({ kind }: { kind: string }) {
  if (kind === 'ride') {
    return (
      <svg viewBox="0 0 48 48" aria-hidden="true">
        <circle cx="12" cy="34" r="6" /><circle cx="36" cy="34" r="6" />
        <path d="m12 34 8-14h9l7 14H22l-4-8m11-6 4-6h5" />
        <path d="M20 20h-5l-3 6" />
      </svg>
    );
  }
  if (kind === 'helmet') {
    return (
      <svg viewBox="0 0 48 48" aria-hidden="true">
        <path d="M8 27a16 16 0 0 1 32 0v5H23a6 6 0 0 1-6-6v-3" />
        <path d="M8 27h8m24 0H27l-4 5m-4-17a16 16 0 0 1 16 12" />
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 48 48" aria-hidden="true">
      <path d="M8 13h32v23H8zM16 13V9h16v4M16 22h16m-16 7h10" />
      <path d="m31 30 3 3 6-7" />
    </svg>
  );
}

function RidePreview() {
  return (
    <div className="ride-preview" aria-label="Illustration of a SafeRide trip in the app">
      <div className="ride-preview__map" aria-hidden="true">
        <span className="map-street map-street--one" />
        <span className="map-street map-street--two" />
        <span className="map-street map-street--three" />
        <span className="map-street map-street--four" />
        <span className="map-route" />
        <span className="map-pin map-pin--start"><i /></span>
        <span className="map-pin map-pin--end"><i /></span>
        <span className="map-label map-label--one">Mansa</span>
        <span className="map-label map-label--two">Town centre</span>
      </div>
      <div className="ride-preview__trip">
        <div className="ride-preview__topline">
          <span className="ride-preview__avatar">SR</span>
          <span><strong>Your ride is on the way</strong><small>Verified SafeRide partner</small></span>
          <span className="ride-preview__check" aria-label="Verified">✓</span>
        </div>
        <div className="ride-preview__route">
          <span className="route-dots"><i /><i /></span>
          <span><small>PICKUP</small><strong>You're here</strong></span>
          <span><small>DESTINATION</small><strong>Town centre</strong></span>
        </div>
        <div className="ride-preview__status"><span /> Live trip tracking <span className="ride-preview__time">On the way</span></div>
      </div>
      <div className="ride-preview__badge"><span>✓</span> Rider verified</div>
    </div>
  );
}

export default function Home() {
  usePageMeta('', 'SafeRide connects you with licensed, verified motorbike riders in Mansa, with live trip tracking and accountability built in.');

  return (
    <>
      <section className="home-hero">
        <div className="container home-hero__inner">
          <div className="home-hero__copy">
            <p className="eyebrow"><span className="eyebrow__dot" /> Now in Mansa, Zambia</p>
            <h1>Good rides.<br /><span>Good people.</span></h1>
            <p className="lead">The easier way to get around town. Ride with verified motorbike riders and stay in the loop from pickup to arrival.</p>
            <div className="home-hero__actions">
              <DownloadButtons />
              <Link to="/#ride-info" className="text-link">How SafeRide works <span aria-hidden="true">→</span></Link>
            </div>
            <p className="home-hero__note">Local rides, with your safety in mind.</p>
          </div>
          <RidePreview />
        </div>
        <div className="home-hero__ribbon" aria-hidden="true"><span>SAFE RIDES, MADE SIMPLE</span><i>✳</i><span>BUILT FOR YOUR CITY</span><i>✳</i><span>SAFE RIDES, MADE SIMPLE</span></div>
      </section>

      <section className="section home-services" aria-labelledby="services-title">
        <div className="container">
          <div className="section-heading">
            <div><p className="eyebrow">One app. A better way around.</p><h2 id="services-title">Find your way with SafeRide</h2></div>
            <p>Whether you're catching a ride or joining the road, there's a place for you here.</p>
          </div>
          <div className="service-grid">
            {services.map((service) => (
              <article className="service-card" key={service.number}>
                <div className="service-card__top"><span className="service-card__number">{service.number}</span><span className="service-card__icon"><ServiceIcon kind={service.icon} /></span></div>
                <h3>{service.title}</h3>
                <p>{service.description}</p>
                <Link to={service.to} className="service-card__link">{service.action}<span aria-hidden="true">↗</span></Link>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="safety-section">
        <div className="container safety-section__inner">
          <div className="safety-mark" aria-hidden="true"><span>SR</span><i>✓</i></div>
          <div className="safety-section__copy">
            <p className="eyebrow">Your safety rides with you</p>
            <h2>A little more peace of mind, every trip.</h2>
            <p>We designed SafeRide around trust and accountability, so you can focus on getting where you need to go.</p>
            <ul className="safety-list">
              {safetyPoints.map((point) => <li key={point}><span aria-hidden="true">✓</span>{point}</li>)}
            </ul>
            <Link to="/#ride-info" className="btn btn--primary">How to book a ride <span aria-hidden="true">→</span></Link>
          </div>
        </div>
      </section>

      <section className="section home-steps" id="ride-info">
        <div className="container">
          <div className="section-heading section-heading--center">
            <div><p className="eyebrow">Ride with SafeRide</p><h2>Your next ride is three steps away</h2></div>
            <p>Book in the app, meet your verified rider, and follow your trip to arrival.</p>
          </div>
          <ol className="home-step-grid">
            <li><span>01</span><h3>Choose your destination</h3><p>Create your customer account, set your pickup and destination, and review the estimated fare.</p></li>
            <li><span>02</span><h3>Meet your rider</h3><p>Choose a nearby verified rider and check their details before you get on.</p></li>
            <li><span>03</span><h3>Track and enjoy your ride</h3><p>Keep the app open to follow your trip. When you arrive, rate your rider.</p></li>
          </ol>
        </div>
      </section>

      <section className="home-join">
        <div className="container home-join__inner">
          <div><p className="eyebrow">For riders</p><h2>Take your next step with SafeRide.</h2><p>Get verified, meet more customers and grow your riding business with a local team behind you.</p></div>
          <Link to="/become-a-rider" className="btn btn--dark">Become a rider <span aria-hidden="true">→</span></Link>
        </div>
      </section>
    </>
  );
}
