import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { ConfirmModal, PageHeader, PagedTable, SearchInput, SelectField, StatusBadge } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime, fmtLpa } from '../../utils/format';

const JOB_STATUSES = ['DRAFT', 'PENDING_APPROVAL', 'OPEN', 'CLOSED', 'REJECTED'];

export default function RecruiterJobs() {
  const toast = useToast();
  const [f, setF] = useState({ q: '', status: '' });
  const list = usePagedList('/jobs', f, { sort: 'createdAt,desc' });
  const [action, setAction] = useState(null);
  const [busy, setBusy] = useState(false);

  const run = async () => {
    setBusy(true);
    try {
      if (action.kind === 'delete') await api.delete(`/jobs/${action.job.id}`);
      else await api.post(`/jobs/${action.job.id}/${action.kind}`);
      toast.success('Job updated');
      setAction(null);
      list.reload();
    } catch (e) { toast.error(errorMessage(e)); setAction(null); } finally { setBusy(false); }
  };
  const messages = {
    submit: 'Submit this job to the placement office for approval?', open: 'Re-open this job for applications?',
    close: 'Close this job? Students will no longer be able to apply.', delete: 'Delete this job permanently? This is only possible if nobody has applied.',
  };

  return (
    <>
      <PageHeader title="Manage Jobs" subtitle="Jobs posted by your company." actions={<Link to="/recruiter/jobs/new" className="btn btn-primary"><i className="bi bi-plus-lg me-1" />Create job</Link>} />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search jobs" /></div>
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={JOB_STATUSES} onChange={(v) => setF({ ...f, status: v })} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No jobs yet" emptyText="Create your first job posting." columns={[
          { key: 'title', label: 'Title', sortKey: 'title', render: (j) => <><Link to={`/recruiter/jobs/${j.id}/applicants`}>{j.title}</Link>{j.reviewRemarks && j.status === 'REJECTED' && <div className="small text-danger">{j.reviewRemarks}</div>}</> },
          { key: 'status', label: 'Status', sortKey: 'status', render: (j) => <StatusBadge status={j.status} /> },
          { key: 'salaryPackage', label: 'Package', render: (j) => fmtLpa(j.salaryPackage) },
          { key: 'applicationDeadline', label: 'Deadline', sortKey: 'applicationDeadline', render: (j) => fmtDateTime(j.applicationDeadline) },
          { key: 'applicationCount', label: 'Applicants' },
          { key: 'actions', label: '', render: (j) => (
            <div className="btn-group btn-group-sm">
              <Link className="btn btn-outline-secondary" to={`/recruiter/jobs/${j.id}/applicants`}>Applicants</Link>
              <Link className="btn btn-outline-primary" to={`/recruiter/jobs/${j.id}/edit`}>Edit</Link>
              {(j.status === 'DRAFT' || j.status === 'REJECTED') && <button className="btn btn-outline-success" onClick={() => setAction({ job: j, kind: 'submit' })}>Submit</button>}
              {j.status === 'OPEN' && <button className="btn btn-outline-warning" onClick={() => setAction({ job: j, kind: 'close' })}>Close</button>}
              {j.status === 'CLOSED' && <button className="btn btn-outline-success" onClick={() => setAction({ job: j, kind: 'open' })}>Re-open</button>}
              <button className="btn btn-outline-danger" onClick={() => setAction({ job: j, kind: 'delete' })}><i className="bi bi-trash" /></button>
            </div>
          ) },
        ]} />
      </div></div>
      <ConfirmModal show={!!action} danger={action?.kind === 'delete' || action?.kind === 'close'} busy={busy} message={action ? messages[action.kind] : ''} confirmText="Confirm" onConfirm={run} onCancel={() => setAction(null)} />
    </>
  );
}
