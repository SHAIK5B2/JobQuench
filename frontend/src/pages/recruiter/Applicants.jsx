import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Modal, PageHeader, PagedTable, SearchInput, SelectField, StatusBadge, SubmitButton, TextArea, TextField } from '../../components/ui';
import { StageTrack } from '../../components/viz';
import { StatusModal } from '../../components/workflow';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime, ROLE_HOME } from '../../utils/format';
import { APPLICATION_STATUSES } from '../../utils/transitions';

function NotifyModal({ show, jobId, onClose }) {
  const toast = useToast();
  const [f, setF] = useState({ title: '', message: '', status: '' });
  const [busy, setBusy] = useState(false);
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const { data } = await api.post(`/applications/job/${jobId}/notify`, { title: f.title.trim(), message: f.message.trim(), status: f.status || null });
      toast.success(data.message || 'Applicants notified');
      setF({ title: '', message: '', status: '' });
      onClose();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  return (
    <Modal show={show} title="Notify applicants" onClose={onClose}>
      <form onSubmit={submit}>
        <TextField label="Title" required value={f.title} maxLength={200} onChange={(v) => setF({ ...f, title: v })} />
        <TextArea label="Message" required value={f.message} maxLength={1000} onChange={(v) => setF({ ...f, message: v })} />
        <SelectField label="Only applicants with status" value={f.status} placeholder="All applicants" options={APPLICATION_STATUSES} onChange={(v) => setF({ ...f, status: v })} />
        <div className="text-end"><SubmitButton busy={busy}>Send</SubmitButton></div>
      </form>
    </Modal>
  );
}

/** Applicants for one job (/jobs/:id/applicants) or for all jobs (/applications). Shared with placement officers. */
export default function Applicants() {
  const { id } = useParams();
  const { primaryRole } = useAuth();
  const base = ROLE_HOME[primaryRole];
  const [f, setF] = useState({ q: '', status: '', minCgpa: '', maxBacklogs: '', skill: '' });
  const url = id ? `/applications/job/${id}` : '/applications';
  const list = usePagedList(url, id ? f : { q: f.q, status: f.status }, { sort: 'appliedAt,desc' });
  const job = useFetch(id ? `/jobs/${id}` : null, null, { enabled: !!id });
  const [status, setStatus] = useState(null);
  const [notify, setNotify] = useState(false);
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  return (
    <>
      <PageHeader title={job.data ? `Applicants: ${job.data.title}` : 'Applicants'} subtitle={job.data?.companyName}
        actions={id && <><Link to={`${base}/jobs`} className="btn btn-outline-secondary">Back to jobs</Link><button className="btn btn-primary" onClick={() => setNotify(true)}><i className="bi bi-megaphone me-1" aria-hidden="true" />Notify applicants</button></>} />
      <div className="filter-bar" role="search" aria-label="Filter applicants">
        <SearchInput value={f.q} onChange={set('q')} placeholder="Search name, email or reg. no." />
        <SelectField className="mb-0" aria-label="Status" value={f.status} placeholder="All statuses" options={APPLICATION_STATUSES} onChange={set('status')} />
        {id && (
          <>
            <input type="number" step="0.1" min="0" max="10" className="form-control" aria-label="Minimum CGPA" placeholder="Min CGPA" value={f.minCgpa} onChange={(e) => set('minCgpa')(e.target.value)} />
            <input type="number" min="0" className="form-control" aria-label="Maximum backlogs" placeholder="Max backlogs" value={f.maxBacklogs} onChange={(e) => set('maxBacklogs')(e.target.value)} />
            <input className="form-control" aria-label="Skill" placeholder="Skill" value={f.skill} onChange={(e) => set('skill')(e.target.value)} />
          </>
        )}
      </div>
      <div className="card"><div className="card-body">
        <PagedTable list={list} emptyTitle="No applicants found" columns={[
          { key: 'studentName', label: 'Student', render: (a) => <><Link to={`${base}/applications/${a.id}`}>{a.studentName}</Link><div className="small text-muted">{a.registrationNumber}</div></> },
          ...(id ? [] : [{ key: 'jobTitle', label: 'Job', render: (a) => <>{a.jobTitle}<div className="small text-muted">{a.companyName}</div></> }]),
          { key: 'departmentName', label: 'Department' },
          { key: 'cgpa', label: 'CGPA / Backlogs', render: (a) => `${a.cgpa ?? '-'} / ${a.backlogCount ?? 0}` },
          { key: 'matchPercentage', label: 'Match', sortKey: 'matchPercentage', render: (a) => (a.matchPercentage != null ? `${a.matchPercentage}%` : '-') },
          { key: 'status', label: 'Status', sortKey: 'status', render: (a) => <><StatusBadge status={a.status} /><div className="mt-2"><StageTrack status={a.status} /></div></> },
          { key: 'appliedAt', label: 'Applied', sortKey: 'appliedAt', render: (a) => fmtDateTime(a.appliedAt) },
          { key: 'actions', label: '', render: (a) => (
            <div className="btn-group btn-group-sm">
              <Link className="btn btn-outline-secondary" to={`${base}/applications/${a.id}`}>View</Link>
              <button className="btn btn-outline-primary" onClick={() => setStatus(a)}>Status</button>
            </div>
          ) },
        ]} />
      </div></div>
      <StatusModal application={status} onClose={() => setStatus(null)} onDone={list.reload} />
      {id && <NotifyModal show={notify} jobId={id} onClose={() => setNotify(false)} />}
    </>
  );
}
