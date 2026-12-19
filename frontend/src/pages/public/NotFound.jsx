import { Link } from 'react-router-dom';
import BrandMark from '../../components/BrandMark';
import usePageTitle from '../../hooks/usePageTitle';
import { useAuth } from '../../context/AuthContext';

export default function NotFound() {
  const { user, homePath } = useAuth();
  usePageTitle('Page not found');
  return (
    <main id="main" className="notfound">
      <BrandMark />
      <h1>This page does not exist</h1>
      <p>The address may be mistyped, or the page may have moved.</p>
      <div className="d-flex flex-wrap gap-2 justify-content-center">
        {user && <Link to={homePath} className="btn btn-primary">Go to your dashboard</Link>}
        <Link to="/" className={`btn ${user ? 'btn-outline-primary' : 'btn-primary'}`}>Go to the home page</Link>
      </div>
    </main>
  );
}
