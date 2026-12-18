import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';

const links = [
  { to: '/ride', label: 'Ride' },
  { to: '/become-a-rider', label: 'Become a rider' },
  { to: '/support', label: 'Support' },
];

function Logo() {
  return (
    <svg width="28" height="28" viewBox="0 0 64 64" aria-hidden="true">
      <rect width="64" height="64" rx="14" fill="var(--color-primary)" />
      <path d="M32 12l16 6v12c0 10-6.5 17.5-16 22-9.5-4.5-16-12-16-22V18l16-6z" fill="#fff" />
      <path d="M24 32l5.5 5.5L40 26" fill="none" stroke="var(--color-primary)" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export default function Layout() {
  const [open, setOpen] = useState(false);
  const { pathname } = useLocation();

  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);

  const close = () => setOpen(false);

  return (
    <>
      <header className="site-header">
        <div className="container site-header__inner">
          <Link to="/" className="brand" onClick={close}>
            <Logo />
            <span>SafeRide</span>
          </Link>
          <button
            type="button"
            className="menu-toggle"
            aria-expanded={open}
            aria-controls="primary-nav"
            onClick={() => setOpen((v) => !v)}
          >
            {open ? 'Close' : 'Menu'}
          </button>
          <nav id="primary-nav" className={`nav${open ? ' nav--open' : ''}`} aria-label="Primary">
            {links.map((l) => (
              <NavLink key={l.to} to={l.to} onClick={close} className={({ isActive }) => (isActive ? 'active' : undefined)}>
                {l.label}
              </NavLink>
            ))}
          </nav>
        </div>
      </header>

      <main>
        <Outlet />
      </main>

      <footer className="site-footer">
        <div className="container site-footer__inner">
          <p>&copy; {new Date().getFullYear()} SafeRide. Safer motorbike rides, one verified rider at a time.</p>
          <div className="footer-links">
            <Link to="/support">Support</Link>
            <Link to="/terms">Terms</Link>
            <Link to="/privacy">Privacy</Link>
          </div>
        </div>
      </footer>
    </>
  );
}