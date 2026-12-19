import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Async, DataTable, Modal, PageHeader, StatusBadge, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime } from '../../utils/format';

export default function AlumniMentorship() {
  const toast = useToast();
  const state = useFetch('/mentorship/my');
  const [target, setTarget] = useState(null);
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  const respond = async (accept) => {
    if (!accept && !message.trim()) { toast.error('Please add a short reason when declining.'); return; }
    setBusy(true);
    try {
      await api.put(`/mentorship/${target.id}/respond`, { accept, message: message.trim() || null });
      toast.success(accept ? 'Request accepted' : 'Request declined');
      setTarget(null); setMessage(''); state.reload();
    } catch (e) { toast.error(errorMessage(e)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Mentorship Requests" subtitle="Students who asked for your guidance." />
      <div className="card border-0 shadow-sm"><div className="card-body">
        <Async state={state}>
          {(rows) => <DataTable rows={rows} emptyTitle="No requests yet" columns={[
            { key: 'studentName', label: 'Student' }, { key: 'message', label: 'Message' }, { key: 'status', label: 'Status', render: (m) => <StatusBadge status={m.status} /> },
            { key: 'createdAt', label: 'Received', render: (m) => fmtDateTime(m.createdAt) },
            { key: 'actions', label: '', render: (m) => (
              <div className="btn-group btn-group-sm">
                {m.status === 'PENDING' && <button className="btn btn-outline-primary" onClick={() => { setTarget(m); setMessage(''); }}>Respond</button>}
                {m.status === 'ACCEPTED' && <Link className="btn btn-outline-primary" to={`/alumni/chat?to=${m.studentUserId}`}>Chat</Link>}
              </div>
            ) },
          ]} />}
        </Async>
      </div></div>
      <Modal show={!!target} title={`Request from ${target?.studentName || ''}`} onClose={() => setTarget(null)}
        footer={<><button className="btn btn-outline-danger" disabled={busy} onClick={() => respond(false)}>Decline</button><button className="btn btn-success" disabled={busy} onClick={() => respond(true)}>Accept</button></>}>
        <blockquote className="border-start ps-3 text-muted">{target?.message}</blockquote>
        <TextArea label="Your reply (required when declining)" value={message} onChange={setMessage} />
      </Modal>
    </>
  );
}
