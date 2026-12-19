import { useEffect, useState } from 'react';
import api, { errorMessage } from '../../api/client';
import { Async, Card, PageHeader, SubmitButton, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

const META = {
  'matching.weight.skills': 'Skills weight', 'matching.weight.cgpa': 'CGPA weight', 'matching.weight.department': 'Department weight',
  'matching.weight.graduation-year': 'Graduation year weight', 'matching.weight.academic': 'Academic qualification weight', 'matching.weight.preference': 'Preference weight',
  'notification.email.enabled': 'Send e-mail notifications', 'notification.deadline-reminder-days': 'Deadline reminder (days before)',
  'notification.interview-reminder-hours': 'Interview reminder (hours before)', 'application.allow-withdraw': 'Allow students to withdraw applications',
  'system.announcement': 'Announcement banner (shown on dashboards; leave empty for none)',
};
const GROUPS = [
  ['Rule-based job matching', (k) => k.startsWith('matching.')],
  ['Notifications', (k) => k.startsWith('notification.')],
  ['Applications and announcements', (k) => k.startsWith('application.') || k.startsWith('system.')],
];

function EmailCard() {
  const toast = useToast();
  const status = useFetch('/admin/email/status');
  const [to, setTo] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const send = async (e) => {
    e.preventDefault();
    if (!/^\S+@\S+\.\S+$/.test(to.trim())) { setError('Enter a valid e-mail address'); return; }
    setError('');
    setBusy(true);
    try { const { data } = await api.post('/admin/email/test', { to: to.trim() }, { timeout: 60000 }); toast.success(data.message); } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  return (
    <Card title="E-mail delivery" className="mb-3">
      <Async state={status}>
        {(s) => (
          <>
            <p className="mb-2">Status: {s.enabled ? <span className="badge text-bg-success">Enabled</span> : <span className="badge text-bg-secondary">Disabled</span>}
              {s.enabled && <span className="text-muted ms-2">SMTP host {s.host || 'not set'}, sender {s.from}</span>}</p>
            {!s.enabled && <div className="alert alert-warning small">E-mail is off, so users only get in-app notifications. Set <code>MAIL_ENABLED=true</code>, <code>MAIL_HOST</code>, <code>MAIL_PORT</code>, <code>MAIL_USERNAME</code>, <code>MAIL_PASSWORD</code> and <code>MAIL_FROM</code>, then restart the backend.</div>}
            <form className="row g-2 align-items-end" onSubmit={send}>
              <TextField className="col-md-8 mb-0" label="Send a test e-mail to" type="email" value={to} error={error} onChange={setTo} />
              <div className="col-md-4"><button className="btn btn-outline-primary w-100" disabled={busy || !s.enabled}>{busy ? 'Sending…' : 'Send test e-mail'}</button></div>
            </form>
          </>
        )}
      </Async>
    </Card>
  );
}

export default function Settings() {
  const toast = useToast();
  const state = useFetch('/admin/settings');
  const [values, setValues] = useState(null);
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  useEffect(() => { if (state.data) setValues(state.data); }, [state.data]);

  const isBool = (k) => k === 'notification.email.enabled' || k === 'application.allow-withdraw';
  const save = async (e) => {
    e.preventDefault();
    const er = {};
    Object.entries(values).forEach(([k, v]) => {
      if ((k.startsWith('matching.') || k.includes('reminder')) && (v === '' || Number.isNaN(Number(v)) || Number(v) < 0)) er[k] = 'Must be a non-negative number';
    });
    setErrors(er);
    if (Object.keys(er).length) return;
    setBusy(true);
    try { const { data } = await api.put('/admin/settings', { values }); setValues(data); toast.success('Settings saved'); } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="System Settings" subtitle="Changes apply immediately. Matching is rule-based (weighted scoring), not machine learning." />
      <EmailCard />
      <Async state={state}>
        {() => values && (
          <form onSubmit={save}>
            {GROUPS.map(([title, test]) => {
              const keys = Object.keys(values).filter(test);
              if (!keys.length) return null;
              return (
                <Card key={title} title={title} className="mb-3">
                  <div className="row">
                    {keys.map((k) => (
                      <div className={k === 'system.announcement' ? 'col-12 mb-3' : 'col-md-6 mb-3'} key={k}>
                        {isBool(k) ? (
                          <div className="form-check form-switch"><input id={k} type="checkbox" role="switch" className="form-check-input" checked={values[k] === 'true'} onChange={(e) => setValues({ ...values, [k]: String(e.target.checked) })} /><label htmlFor={k} className="form-check-label">{META[k] || k}</label></div>
                        ) : (
                          <>
                            <label htmlFor={k} className="form-label fw-medium">{META[k] || k}</label>
                            {k === 'system.announcement'
                              ? <textarea id={k} className="form-control" rows={2} maxLength={500} value={values[k]} onChange={(e) => setValues({ ...values, [k]: e.target.value })} />
                              : <input id={k} type="number" step="any" min="0" className={`form-control ${errors[k] ? 'is-invalid' : ''}`} value={values[k]} onChange={(e) => setValues({ ...values, [k]: e.target.value })} />}
                            {errors[k] && <div className="invalid-feedback">{errors[k]}</div>}
                          </>
                        )}
                      </div>
                    ))}
                  </div>
                </Card>
              );
            })}
            <SubmitButton busy={busy}>Save settings</SubmitButton>
          </form>
        )}
      </Async>
    </>
  );
}
