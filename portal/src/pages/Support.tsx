import { config } from '../config';
import { usePageMeta } from '../lib/usePageMeta';

const faqs = [
  {
    q: 'How are riders verified?',
    a: 'Riders upload their driver’s licence and vehicle details. Our team reviews them and only approved riders can go online and take trips.',
  },
  {
    q: 'What if I feel unsafe or have a complaint?',
    a: 'Contact us with the date, time and rider details. Trips are logged, which helps us investigate and, where needed, suspend a rider.',
  },
  {
    q: 'My rider application was rejected. What now?',
    a: 'You will see the reason in the rider app. Fix the issue, such as an unclear document, and contact us so we can look at it again.',
  },
  {
    q: 'Is SafeRide available outside Mansa?',
    a: 'We are launching in Mansa first and plan to expand to other towns afterwards.',
  },
];

export default function Support() {
  usePageMeta('Support', 'Get help with SafeRide: contact details and answers to common questions.');
  const { supportEmail, supportPhone } = config;

  return (
    <>
      <section className="page-head">
        <div className="container">
          <h1>Support</h1>
          <p className="lead">We are here to help riders and customers.</p>
        </div>
      </section>

      <section className="section">
        <div className="container grid grid--2">
          <div>
            <h2>Contact us</h2>
            {supportEmail || supportPhone ? (
              <ul className="plain-list">
                {supportEmail && (
                  <li>
                    Email: <a href={`mailto:${supportEmail}`}>{supportEmail}</a>
                  </li>
                )}
                {supportPhone && (
                  <li>
                    Phone: <a href={`tel:${supportPhone.replace(/\s/g, '')}`}>{supportPhone}</a>
                  </li>
                )}
              </ul>
            ) : (
              <p>Contact details will be published here soon.</p>
            )}
          </div>
          <div>
            <h2>Common questions</h2>
            {faqs.map((f) => (
              <details key={f.q} className="faq">
                <summary>{f.q}</summary>
                <p>{f.a}</p>
              </details>
            ))}
          </div>
        </div>
      </section>
    </>
  );
}