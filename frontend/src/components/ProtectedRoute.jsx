import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Loader } from './ui';

/** Requires a signed-in user holding one of `roles`; otherwise redirects to login or to the user's own home. */
export default function ProtectedRoute({ roles }) {
  const { user, loading, hasRole, homePath } = useAuth();
  const location = useLocation();
  if (loading) return <Loader text="Checking your session..." />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (roles && !hasRole(...roles)) return <Navigate to={homePath} replace />;
  return <Outlet />;
}
