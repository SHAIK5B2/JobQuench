import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Async, ConfirmModal, DataTable, PageHeader, StatusBadge } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime } from '../../utils/format';

export default function Mentorship() {
  const toast = useToast();
  const state = useFetch('/mentorship/my');
  const [cancel, setCancel] = useState(null);
  const [busy, setBusy] = useState(false);

  const doCancel = async () => {
    setBusy(true);
    try {
      await api.delete(`/mentorship/${cancel.id}`);
      toast.success('Request cancelled');
      setCancel(null);
      state.reload();
    } catch (e) { toast.error(errorMessage(e)); setCancel(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Mentorship Requests" subtitle="Requests you have sent to alumni." actions={<Link to="/student/alumni" className="btn btn-primary">Find a mentor</Link>} />
      <div className="card border-0 shadow-sm"><div className="card-body">
        <Async state={state}>
          {(rows) => (
            <DataTable rows={rows} emptyTitle="No mentorship requests" emptyText="Browse the alumni directory to request mentorship." columns={[
              { key: 'alumniName', label: 'Alumnus', render: (m) => <>{m.alumniName}<div className="small text-muted">{m.alumniCompany}</div></> },
              { key: 'message', label: 'Your message' },
              { key: 'status', label: 'Status', render: (m) => <StatusBadge status={m.status} /> },
              { key: 'responseMessage', label: 'Response', render: (m) => m.responseMessage || '-' },
              { key: 'createdAt', label: 'Sent', render: (m) => fmtDateTime(m.createdAt) },
              { key: 'actions', label: '', render: (m) => (
                <div className="d-flex gap-1">
                  {m.status === 'ACCEPTED' && <Link to={`/student/chat?to=${m.alumniUserId}`} className="btn btn-sm btn-outline-primary">Chat</Link>}
                  {m.status === 'PENDING' && <button className="btn btn-sm btn-outline-danger" onClick={() => setCancel(m)}>Cancel</button>}
                </div>
              ) },
            ]} />
          )}
        </Async>
      </div></div>
      <ConfirmModal show={!!cancel} danger busy={busy} message="Cancel this mentorship request?" confirmText="Cancel request" onConfirm={doCancel} onCancel={() => setCancel(null)} />
    </>
  );
}
