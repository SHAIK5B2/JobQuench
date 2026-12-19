import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import AuthShell from '../../components/AuthShell';
import { SubmitButton, TextField } from '../../components/ui';

export default function ResetPassword() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const [form, setForm] = useState({ password: '', confirm: '' });
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password !== form.confirm) { setError('Passwords do not match.'); return; }
    setBusy(true);
    try {
      await api.post('/auth/reset-password', { token, newPassword: form.password });
      setDone(true);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell title="Set a new password" subtitle="Choose a password you have not used here before." footer={<Link to="/login">Back to sign in</Link>}>
      {!token && <div className="alert alert-warning">This page needs the link from your reset e-mail.</div>}
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {done ? (
        <div className="alert alert-success" role="status">Your password has been reset. <Link to="/login">Sign in</Link></div>
      ) : (
        <form onSubmit={submit}>
          <TextField label="New password" type="password" required value={form.password} autoComplete="new-password"
            help="At least 8 characters with a letter and a digit" onChange={(v) => setForm({ ...form, password: v })} />
          <TextField label="Confirm password" type="password" required value={form.confirm} autoComplete="new-password"
            onChange={(v) => setForm({ ...form, confirm: v })} />
          <SubmitButton busy={busy} className="btn-primary w-100" disabled={!token}>Reset password</SubmitButton>
        </form>
      )}
    </AuthShell>
  );
}
