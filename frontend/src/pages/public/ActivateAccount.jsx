import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import AuthShell from '../../components/AuthShell';
import { Loader } from '../../components/ui';

export default function ActivateAccount() {
  const [params] = useSearchParams();
  const token = params.get('token');
  const [state, setState] = useState({ loading: !!token, message: '', error: token ? '' : 'The activation link is missing its token.' });

  useEffect(() => {
    if (!token) return;
    api.get('/auth/activate', { params: { token } })
      .then((r) => setState({ loading: false, message: r.data.message, error: '' }))
      .catch((e) => setState({ loading: false, message: '', error: errorMessage(e) }));
  }, [token]);

  return (
    <AuthShell title="Account activation" subtitle="We are checking your activation link.">
      {state.loading && <Loader text="Activating..." />}
      {state.message && <div className="alert alert-success" role="status">{state.message}</div>}
      {state.error && <div className="alert alert-danger" role="alert">{state.error}</div>}
      {!state.loading && <Link to="/login" className="btn btn-primary w-100">Go to sign in</Link>}
    </AuthShell>
  );
}
