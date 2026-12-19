import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import { getStoredAuth } from '../api/auth';

const links = [
  { to: '/', label: 'Home' },
  { to: '/become-a-rider', label: 'Become a rider' },
  { to: '/support', label: 'Support' },
];

function Logo() {
  return (
    <span className="brand__mark" aria-hidden="true">
      <img src="/logo-icon.webp" alt="" />
    </span>
  );
}

export default function Layout() {
  const [open, setOpen] = useState(false);
  const { pathname, hash } = useLocation();
  const visibleLinks = getStoredAuth()?.accessToken
    ? [{ to: '/rider/dashboard', label: 'Dashboard' }, { to: '/support', label: 'Support' }]
    : links;

  useEffect(() => {
    if (hash) {
      const target = document.querySelector(hash);
      if (target) {
        target.scrollIntoView({ behavior: 'smooth', block: 'start' });
        return;
      }
    }
    window.scrollTo(0, 0);
  }, [pathname, hash]);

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
            {visibleLinks.map((l) => (
              <NavLink
                key={l.to}
                to={l.to}
                onClick={close}
                className={({ isActive }) => (isActive ? 'active' : undefined)}
              >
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
