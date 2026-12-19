import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../utils/theme';
import BrandMark from './BrandMark';

// These screens draw their own two-panel layout (see AuthShell), so they get no site navigation or footer.
const AUTH_PATHS = ['/login', '/register', '/forgot-password', '/reset-password', '/activate'];

export function ThemeButton({ className = 'icon-btn' }) {
  const [theme, toggle] = useTheme();
  const next = theme === 'dark' ? 'light' : 'dark';
  return (
    <button type="button" className={className} onClick={toggle} aria-label={`Switch to ${next} theme`} title={`${next === 'dark' ? 'Dark' : 'Light'} theme`}>
      <i className={`bi bi-${theme === 'dark' ? 'sun' : 'moon-stars'}`} aria-hidden="true" />
    </button>
  );
}

export default function PublicLayout() {
  const { pathname } = useLocation();
  const { user, homePath, logout } = useAuth();
  const [sheet, setSheet] = useState(false);
  useEffect(() => { setSheet(false); }, [pathname]);

  if (AUTH_PATHS.includes(pathname.replace(/\/+$/, ''))) return <Outlet />;

  const linkClass = ({ isActive }) => `pub-link${isActive ? ' active' : ''}`;
  return (
    <div className="pub">
      <a href="#main" className="skip-link">Skip to content</a>
      <header className="pub-nav">
        <div className="pub-wrap">
          <Link to="/" className="pub-brand" aria-label="JobQuench home"><BrandMark /><span className="brand-word">JobQuench</span></Link>
          <nav className="pub-links" aria-label="Main">
            <NavLink className={linkClass} to="/" end>Home</NavLink>
            <NavLink className={linkClass} to="/about">About</NavLink>
          </nav>
          <div className="pub-actions">
            <ThemeButton />
            {user ? (
              <>
                <button type="button" className="pub-link btn-text" onClick={logout}>Sign out</button>
                <Link className="btn-hero sm" to={homePath}>Go to dashboard</Link>
              </>
            ) : (
              <>
                <Link className="pub-link btn-text" to="/login">Sign in</Link>
                <Link className="btn-hero sm" to="/register">Create account</Link>
              </>
            )}
            <button type="button" className="icon-btn pub-menu-btn" aria-label={sheet ? 'Close menu' : 'Open menu'} aria-expanded={sheet} aria-controls="pub-sheet" onClick={() => setSheet((s) => !s)}>
              <i className={`bi bi-${sheet ? 'x-lg' : 'list'}`} aria-hidden="true" />
            </button>
          </div>
        </div>
        {sheet && (
          <div className="pub-sheet" id="pub-sheet">
            <NavLink className={linkClass} to="/" end>Home</NavLink>
            <NavLink className={linkClass} to="/about">About</NavLink>
            {user ? (
              <button type="button" className="pub-link text-start" onClick={logout}>Sign out</button>
            ) : (
              <>
                <NavLink className={linkClass} to="/login">Sign in</NavLink>
                <Link className="btn-hero sheet-cta mt-2" to="/register">Create account</Link>
              </>
            )}
          </div>
        )}
      </header>

      <main id="main" style={{ flex: 1 }} tabIndex={-1}><Outlet /></main>

      <footer className="pub-footer">
        <div className="pub-wrap wrap">
          <div>
            <div className="d-flex align-items-center gap-2 mb-2"><BrandMark /><span className="brand-word">JobQuench</span></div>
            <p className="mb-0" style={{ maxWidth: '38ch' }}>A campus placement management system for students, recruiters, placement officers and alumni.</p>
          </div>
          <ul aria-label="Footer">
            <li><Link to="/about">About</Link></li>
            <li><Link to="/login">Sign in</Link></li>
            <li><Link to="/register">Create account</Link></li>
          </ul>
          <div className="fine">&copy; {new Date().getFullYear()} JobQuench</div>
        </div>
      </footer>
    </div>
  );
}
