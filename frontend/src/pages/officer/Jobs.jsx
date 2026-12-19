import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime, fmtLpa } from '../../utils/format';

const JOB_STATUSES = ['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'OPEN', 'CLOSED', 'REJECTED'];

export default function OfficerJobs() {
  const toast = useToast();
  const [params] = useSearchParams();
  const companies = useFetch('/lookups/companies');
  const [f, setF] = useState({ q: '', status: params.get('status') || 'PENDING_APPROVAL', companyId: params.get('companyId') || '' });
  const list = usePagedList('/jobs', f, { sort: 'createdAt,desc' });
  const [job, setJob] = useState(null);
  const [review, setReview] = useState(null);
  const [remarks, setRemarks] = useState('');
  const [publishNow, setPublishNow] = useState(true);
  const [busy, setBusy] = useState(false);

  const decide = async (approve) => {
    if (!approve && !remarks.trim()) { toast.error('Please explain why the job is rejected.'); return; }
    setBusy(true);
    try {
      await api.post(`/jobs/${review.id}/${approve ? 'approve' : 'reject'}`, { remarks: remarks.trim() || null, publishNow });
      toast.success(approve ? 'Job approved' : 'Job rejected');
      setReview(null); setRemarks(''); list.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const act = async (j, kind) => {
    try { await api.post(`/jobs/${j.id}/${kind}`); toast.success('Job updated'); list.reload(); } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <>
      <PageHeader title="Job Approvals" subtitle="Review job postings before students can see them." />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search jobs" /></div>
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={JOB_STATUSES} onChange={(v) => setF({ ...f, status: v })} />
        <SelectField className="col-md-3 mb-0" value={f.companyId} placeholder="All companies" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={(v) => setF({ ...f, companyId: v })} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No jobs match" columns={[
          { key: 'title', label: 'Title', sortKey: 'title', render: (j) => <button className="btn btn-link p-0 text-start" onClick={() => setJob(j)}>{j.title}</button> },
          { key: 'companyName', label: 'Company' }, { key: 'status', label: 'Status', render: (j) => <StatusBadge status={j.status} /> },
          { key: 'salaryPackage', label: 'Package', render: (j) => fmtLpa(j.salaryPackage) },
          { key: 'applicationDeadline', label: 'Deadline', render: (j) => fmtDateTime(j.applicationDeadline) },
          { key: 'applicationCount', label: 'Applicants' },
          { key: 'actions', label: '', render: (j) => (
            <div className="btn-group btn-group-sm">
              {j.status === 'PENDING_APPROVAL' && <button className="btn btn-outline-success" onClick={() => { setReview(j); setRemarks(''); setPublishNow(true); }}>Review</button>}
              {j.status === 'APPROVED' && <button className="btn btn-outline-success" onClick={() => act(j, 'open')}>Open</button>}
              {j.status === 'OPEN' && <button className="btn btn-outline-warning" onClick={() => act(j, 'close')}>Close</button>}
              <Link className="btn btn-outline-secondary" to={`/officer/applications?jobId=${j.id}`}>Applicants</Link>
            </div>
          ) },
        ]} />
      </div></div>

      <Modal show={!!job} title={job?.title} onClose={() => setJob(null)} size="lg">
        {job && (
          <>
            <p className="text-muted">{job.companyName} · {job.location || 'Location not set'} · {pretty2(job.employmentType)} · {fmtLpa(job.salaryPackage)}</p>
            <p style={{ whiteSpace: 'pre-wrap' }}>{job.description}</p>
            {job.responsibilities && <><h6>Responsibilities</h6><p style={{ whiteSpace: 'pre-wrap' }}>{job.responsibilities}</p></>}
            <div className="small mb-2"><strong>Eligibility:</strong> CGPA ≥ {job.minCgpa ?? 'any'}, backlogs ≤ {job.maxBacklogs ?? 'any'}, batch {job.graduationYear ?? 'any'}, departments {job.eligibleDepartments.length ? job.eligibleDepartments.map((d) => d.code).join(', ') : 'all'}</div>
            <div>{job.requiredSkills.map((s) => <span key={s} className="badge text-bg-light border me-1">{s}</span>)}</div>
            {job.reviewRemarks && <div className="alert alert-secondary mt-3 mb-0 small">Review remarks: {job.reviewRemarks}</div>}
          </>
        )}
      </Modal>

      <Modal show={!!review} title={`Review: ${review?.title || ''}`} onClose={() => setReview(null)}
        footer={<><button className="btn btn-danger" disabled={busy} onClick={() => decide(false)}>Reject</button><button className="btn btn-success" disabled={busy} onClick={() => decide(true)}>Approve</button></>}>
        <p className="small text-muted">{review?.companyName} · deadline {fmtDateTime(review?.applicationDeadline)}</p>
        <TextArea label="Remarks (required when rejecting)" value={remarks} onChange={setRemarks} />
        <div className="form-check"><input id="pn" type="checkbox" className="form-check-input" checked={publishNow} onChange={(e) => setPublishNow(e.target.checked)} /><label htmlFor="pn" className="form-check-label">Publish immediately when approving (students are notified)</label></div>
      </Modal>
    </>
  );
}
const pretty2 = (s) => (s ? s.toLowerCase().split('_').map((w) => w[0].toUpperCase() + w.slice(1)).join(' ') : '-');
