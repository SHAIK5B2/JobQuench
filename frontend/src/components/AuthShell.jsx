import { Link } from 'react-router-dom';
import usePageTitle from '../hooks/usePageTitle';
import BrandMark from './BrandMark';
import QuenchCurve from './QuenchCurve';
import { ThemeButton } from './PublicLayout';

/** Two-panel frame for sign in, register and the password screens: the story on the left, the form on the right. */
export default function AuthShell({ title, subtitle, pageTitle, wide = false, children, footer }) {
  usePageTitle(pageTitle || title);
  return (
    <div className="auth">
      <div className="auth-aside">
        <div className="hero-glow" aria-hidden="true" />
        <Link to="/" className="pub-brand" aria-label="JobQuench home"><BrandMark /><span className="brand-word">JobQuench</span></Link>
        <div>
          <h2>Follow every application from applied to accepted</h2>
          <p>Dashboards, interviews and notifications update the moment something changes.</p>
        </div>
        <QuenchCurve compact />
      </div>
      <main id="main" className="auth-main">
        <ThemeButton className="icon-btn auth-top" />
        <Link to="/" className="auth-mobile-brand" aria-label="JobQuench home"><BrandMark /><span className="brand-word">JobQuench</span></Link>
        <div className={`auth-card${wide ? ' wide' : ''}`}>
          <h1>{title}</h1>
          {subtitle && <p className="sub">{subtitle}</p>}
          {children}
          {footer && <p className="auth-foot">{footer}</p>}
        </div>
      </main>
    </div>
  );
}
