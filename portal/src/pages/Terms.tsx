import { usePageMeta } from '../lib/usePageMeta';

export default function Terms() {
  usePageMeta('Terms of Service', 'The terms for using the SafeRide platform as a customer or rider.');

  return (
    <section className="section">
      <div className="container prose">
        <h1>Terms of Service</h1>
        <p className="notice">Draft, last updated December 2026. This text is pending legal review before launch.</p>

        <h2>1. About SafeRide</h2>
        <p>
          SafeRide is a platform that connects customers with licensed, verified motorbike riders. SafeRide does not
          itself provide transport. Trips are carried out by independent riders.
        </p>

        <h2>2. Accounts</h2>
        <p>
          You must give accurate information when you register and keep your login details private. You are responsible
          for activity on your account.
        </p>

        <h2>3. Riders</h2>
        <p>
          Riders must hold a valid driver’s licence and submit the documents we ask for. Riders are approved only after
          review, and SafeRide may reject, suspend or remove a rider at any time, for example for false documents,
          unsafe riding or complaints.
        </p>

        <h2>4. Customers</h2>
        <p>
          Customers must treat riders with respect and pay the agreed fare. Please check that the rider and motorbike
          match the app before you start a trip.
        </p>

        <h2>5. Safety and conduct</h2>
        <p>
          You must follow the traffic laws of Zambia. Riders and customers must not use SafeRide for anything unlawful
          or harmful. Trips are logged, and we may use trip records to investigate complaints and incidents.
        </p>

        <h2>6. Limits of our responsibility</h2>
        <p>
          We work to make trips safer, but we cannot guarantee that every trip will be free from incidents. To the
          extent the law allows, SafeRide is not liable for loss or injury arising from a trip.
        </p>

        <h2>7. Changes</h2>
        <p>We may update these terms. Continued use of SafeRide after a change means you accept the updated terms.</p>
      </div>
    </section>
  );
}