import { useState } from 'react';
import api, { errorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import usePagedList from '../hooks/usePagedList';
import { fmtDate, fmtTime } from '../utils/format';
import { ConfirmModal, PageHeader, PagedTable, SearchInput, SelectField, StatusBadge } from './ui';
import { InterviewModal, ResultModal } from './workflow';

/** Interview management table shared by recruiters and placement officers. */
export default function InterviewList({ title = 'Interviews', subtitle }) {
  const toast = useToast();
  const [f, setF] = useState({ q: '', status: '', from: '', to: '' });
  const list = usePagedList('/interviews', f, { sort: 'interviewDate,desc' });
  const [edit, setEdit] = useState(null);
  const [result, setResult] = useState(null);
  const [cancel, setCancel] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  const doCancel = async () => {
    setBusy(true);
    try {
      await api.post(`/interviews/${cancel.id}/cancel`, { reason: 'Cancelled by organiser' });
      toast.success('Interview cancelled');
      setCancel(null);
      list.reload();
    } catch (e) { toast.error(errorMessage(e)); setCancel(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title={title} subtitle={subtitle} />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={set('q')} placeholder="Search student, company or job" /></div>
        <SelectField className="col-md-2 mb-0" value={f.status} placeholder="All statuses" options={['SCHEDULED', 'RESCHEDULED', 'COMPLETED', 'CANCELLED']} onChange={set('status')} />
        <div className="col-md-2"><input type="date" className="form-control" value={f.from} onChange={(e) => set('from')(e.target.value)} aria-label="From date" /></div>
        <div className="col-md-2"><input type="date" className="form-control" value={f.to} onChange={(e) => set('to')(e.target.value)} aria-label="To date" /></div>
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No interviews found" columns={[
          { key: 'studentName', label: 'Student', render: (i) => <>{i.studentName}<div className="small text-muted">{i.jobTitle}</div></> },
          { key: 'companyName', label: 'Company' },
          { key: 'roundName', label: 'Round' },
          { key: 'interviewDate', label: 'When', sortKey: 'interviewDate', render: (i) => <>{fmtDate(i.interviewDate)}<div className="small text-muted">{fmtTime(i.startTime)}-{fmtTime(i.endTime)}</div></> },
          { key: 'status', label: 'Status', render: (i) => <StatusBadge status={i.status} /> },
          { key: 'result', label: 'Result', render: (i) => <StatusBadge status={i.result} /> },
          { key: 'actions', label: '', render: (i) => (i.status === 'CANCELLED' ? null : (
            <div className="btn-group btn-group-sm">
              {(i.status === 'SCHEDULED' || i.status === 'RESCHEDULED') && <button className="btn btn-outline-primary" onClick={() => setEdit(i)}>Reschedule</button>}
              <button className="btn btn-outline-success" onClick={() => setResult(i)}>Result</button>
              {(i.status === 'SCHEDULED' || i.status === 'RESCHEDULED') && <button className="btn btn-outline-danger" onClick={() => setCancel(i)}>Cancel</button>}
            </div>
          )) },
        ]} />
      </div></div>
      <InterviewModal show={!!edit} interview={edit} onClose={() => setEdit(null)} onDone={list.reload} />
      <ResultModal interview={result} onClose={() => setResult(null)} onDone={list.reload} />
      <ConfirmModal show={!!cancel} danger busy={busy} message="Cancel this interview? The student will be notified." confirmText="Cancel interview" onConfirm={doCancel} onCancel={() => setCancel(null)} />
    </>
  );
}
