import { Link } from 'react-router-dom';
import { usePageMeta } from '../lib/usePageMeta';

const needs = [
  'Your driver’s licence (required): the number, plus a clear photo or scan.',
  'Your national ID (recommended): a clear photo or scan.',
  'Your vehicle permit, if you have one.',
  'Your motorbike details: plate number, make, model, year and colour.',
  'A phone number and email address you can be reached on.',
];

// TODO(sprint 5): replace the notice below with the application form once the API flow is verified.
export default function BecomeRider() {
  usePageMeta('Become a rider', 'Apply to ride with SafeRide: what you need and how verification works.');

  return (
    <>
      <section className="page-head">
        <div className="container">
          <h1>Become a SafeRide rider</h1>
          <p className="lead">
            Customers choose SafeRide because every rider is verified. Here is what you need to apply and how approval
            works.
          </p>
        </div>
      </section>

      <section className="section">
        <div className="container grid grid--2">
          <div>
            <h2>What you will need</h2>
            <ul className="plain-list">
              {needs.map((n) => (
                <li key={n}>{n}</li>
              ))}
            </ul>
          </div>
          <div>
            <h2>How approval works</h2>
            <ol className="plain-list">
              <li>Create your account and submit your details.</li>
              <li>Upload your documents.</li>
              <li>Our team reviews them and approves or rejects your application.</li>
              <li>Once approved, go online in the rider app and start taking trips.</li>
            </ol>
            <div className="notice">
              The online application form is being finished. Questions in the meantime? <Link to="/support">Contact us</Link>.
            </div>
          </div>
        </div>
      </section>
    </>
  );
}