import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import AuthShell from '../../components/AuthShell';
import GoogleSignInButton from '../../components/GoogleSignInButton';
import { SubmitButton, TextField } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { ROLE_HOME } from '../../utils/format';

const ROLE_ORDER = ['ADMIN', 'PLACEMENT_OFFICER', 'RECRUITER', 'STUDENT', 'ALUMNI'];

export default function Login() {
  const { user, login, loginGoogle, homePath } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to={homePath} replace />;

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const u = await login(form.email.trim(), form.password);
      const role = ROLE_ORDER.find((r) => u.roles.includes(r));
      const from = location.state?.from;
      const base = ROLE_HOME[role];
      navigate(from && base && from.startsWith(base) ? from : base || '/', { replace: true });
    } catch (err) {
      setError(errorMessage(err, 'Sign in failed.'));
    } finally {
      setBusy(false);
    }
  };

  const goHome = (u) => {
    const role = ROLE_ORDER.find((r) => u.roles.includes(r));
    navigate(ROLE_HOME[role] || '/', { replace: true });
  };

  const google = async (credential) => {
    setError('');
    try {
      goHome(await loginGoogle(credential));
    } catch (err) {
      const hint = err.response?.status === 404 ? err.response.data : null;
      if (hint?.email) {
        navigate('/register', { state: { email: hint.email, fullName: hint.fullName } });
      } else {
        setError(errorMessage(err, 'Google sign-in failed.'));
      }
    }
  };

  return (
    <AuthShell title="Welcome back" pageTitle="Sign in" subtitle="Sign in to your JobQuench account"
      footer={<>New here? <Link to="/register">Create an account</Link></>}>
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      <form onSubmit={submit}>
        <TextField label="Email" type="email" required autoComplete="username" value={form.email} onChange={(v) => setForm({ ...form, email: v })} />
        <TextField label="Password" type="password" required autoComplete="current-password" value={form.password} onChange={(v) => setForm({ ...form, password: v })} />
        <div className="mb-3"><Link to="/forgot-password" className="small">Forgot password?</Link></div>
        <SubmitButton busy={busy} className="btn-primary w-100">Sign in</SubmitButton>
      </form>
      <GoogleSignInButton onCredential={google} />
    </AuthShell>
  );
}
