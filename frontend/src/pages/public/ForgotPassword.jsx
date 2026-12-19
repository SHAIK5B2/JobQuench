import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import AuthShell from '../../components/AuthShell';
import { SubmitButton, TextField } from '../../components/ui';

export default function ForgotPassword() {
  const [email, setEmail] = useState('');
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const { data } = await api.post('/auth/forgot-password', { email: email.trim() });
      setMsg(data.message);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell title="Forgot your password?" pageTitle="Reset your password" subtitle="Enter your account e-mail and we will send you a reset link."
      footer={<Link to="/login">Back to sign in</Link>}>
      {msg && <div className="alert alert-success" role="status">{msg}</div>}
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {!msg && (
        <form onSubmit={submit}>
          <TextField label="Email" type="email" required autoComplete="username" value={email} onChange={setEmail} />
          <SubmitButton busy={busy} className="btn-primary w-100">Send reset link</SubmitButton>
        </form>
      )}
    </AuthShell>
  );
}
