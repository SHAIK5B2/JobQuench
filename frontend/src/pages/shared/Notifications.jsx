import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Card, Chip, ConfirmModal, EmptyState, ErrorState, Loader, PageHeader, Pagination, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { ROLE_HOME, fmtDateTime, pretty } from '../../utils/format';
import { notifyChanged, resolveLink } from '../../utils/notify';

const TARGETS = [
  { value: '', label: 'Everyone' }, { value: 'STUDENT', label: 'Students' }, { value: 'RECRUITER', label: 'Recruiters' },
  { value: 'ALUMNI', label: 'Alumni' }, { value: 'PLACEMENT_OFFICER', label: 'Placement officers' },
];

function Broadcast() {
  const toast = useToast();
  const [form, setForm] = useState({ title: '', message: '', role: '' });
  const [busy, setBusy] = useState(false);
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const { data } = await api.post('/notifications/broadcast', { title: form.title.trim(), message: form.message.trim(), role: form.role || null });
      toast.success(`Announcement sent${data.sent !== undefined ? ` to ${data.sent} user(s)` : ''}`);
      setForm({ title: '', message: '', role: '' });
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };
  return (
    <Card title="Send an announcement" className="mb-4">
      <form onSubmit={submit}>
        <div className="row">
          <TextField className="col-md-6" label="Title" required maxLength={200} value={form.title} onChange={(v) => setForm({ ...form, title: v })} />
          <SelectField className="col-md-6" label="Audience" options={TARGETS} value={form.role} onChange={(v) => setForm({ ...form, role: v })} />
        </div>
        <TextArea label="Message" required maxLength={1000} value={form.message} onChange={(v) => setForm({ ...form, message: v })} />
        <SubmitButton busy={busy}><i className="bi bi-megaphone me-2" aria-hidden="true" />Send announcement</SubmitButton>
      </form>
    </Card>
  );
}

export default function Notifications() {
  const { hasRole, primaryRole } = useAuth();
  const home = ROLE_HOME[primaryRole] || '';
  const toast = useToast();
  const [unreadOnly, setUnreadOnly] = useState(false);
  const list = usePagedList('/notifications', { unreadOnly }, { size: 10 });
  const [toDelete, setToDelete] = useState(null);
  const [busy, setBusy] = useState(false);

  const run = async (fn, okMsg) => {
    try {
      await fn();
      if (okMsg) toast.success(okMsg);
      notifyChanged();
      list.reload();
    } catch (err) {
      toast.error(errorMessage(err));
    }
  };
  const markRead = (n) => run(() => api.put(`/notifications/${n.id}/read`));
  const markAll = () => run(() => api.put('/notifications/read-all'), 'All notifications marked as read');
  const doDelete = async () => {
    setBusy(true);
    await run(() => api.delete(`/notifications/${toDelete.id}`), 'Notification deleted');
    setBusy(false);
    setToDelete(null);
  };

  const d = list.data;
  return (
    <>
      <PageHeader title="Notifications" subtitle="Updates about applications, interviews, drives and announcements"
        actions={<button className="btn btn-outline-primary" onClick={markAll}><i className="bi bi-check2-all me-1" aria-hidden="true" />Mark all as read</button>} />
      {hasRole('PLACEMENT_OFFICER', 'ADMIN') && <Broadcast />}
      <div className="form-check form-switch mb-3">
        <input className="form-check-input" type="checkbox" role="switch" id="unreadOnly" checked={unreadOnly} onChange={(e) => setUnreadOnly(e.target.checked)} />
        <label className="form-check-label" htmlFor="unreadOnly">Show unread only</label>
      </div>
      {list.loading && !d ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : !d?.content.length ? (
        <EmptyState icon="bell-slash" title="No notifications" text={unreadOnly ? 'You have no unread notifications.' : 'You are all caught up.'} />
      ) : (
        <div className={`viz-frame ${list.loading ? 'is-stale' : ''}`}>
          <ul className="note-list">
            {d.content.map((n) => (
              <li key={n.id} className={`note-row${n.read ? '' : ' unread'}`}>
                <span className="dot" aria-hidden="true" />
                <div className="min-w-0">
                  <div className="d-flex flex-wrap align-items-center gap-2">
                    <span className="t">{n.title}</span>
                    <Chip>{pretty(n.type)}</Chip>
                    {!n.read && <span className="visually-hidden">Unread</span>}
                  </div>
                  <div className="m">{n.message}</div>
                  <div className="meta">
                    <span>{fmtDateTime(n.createdAt)}</span>
                    {n.link && <Link to={resolveLink(n.link, home)} onClick={() => !n.read && markRead(n)}>Open</Link>}
                  </div>
                </div>
                <div className="btn-group btn-group-sm flex-shrink-0">
                  {!n.read && <button className="btn btn-outline-primary" title="Mark as read" aria-label="Mark as read" onClick={() => markRead(n)}><i className="bi bi-check2" aria-hidden="true" /></button>}
                  <button className="btn btn-outline-danger" title="Delete" aria-label="Delete notification" onClick={() => setToDelete(n)}><i className="bi bi-trash" aria-hidden="true" /></button>
                </div>
              </li>
            ))}
          </ul>
          <Pagination page={d.page} totalPages={d.totalPages} totalElements={d.totalElements} size={d.size} onPage={list.setPage} onSize={list.setSize} />
        </div>
      )}
      <ConfirmModal show={!!toDelete} danger confirmText="Delete" title="Delete notification" message="Delete this notification permanently?"
        busy={busy} onConfirm={doDelete} onCancel={() => setToDelete(null)} />
    </>
  );
}
