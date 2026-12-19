import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { PagedTable, PageHeader, SearchInput, SelectField, StatusBadge } from '../../components/ui';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime } from '../../utils/format';
import { APPLICATION_STATUSES } from '../../utils/transitions';

export default function OfficerApplications() {
  const [params] = useSearchParams();
  const departments = useFetch('/lookups/departments');
  const companies = useFetch('/lookups/companies');
  const [f, setF] = useState({ q: '', status: '', companyId: '', departmentId: '', jobId: params.get('jobId') || '' });
  const list = usePagedList('/applications', f);
  return (
    <>
      <PageHeader title="Applications" subtitle="All applications across companies." />
      <div className="row g-2 mb-3">
        <div className="col-md-3"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Student or job" /></div>
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={APPLICATION_STATUSES} onChange={(v) => setF({ ...f, status: v })} />
        <SelectField className="col-md-3 mb-0" value={f.companyId} placeholder="All companies" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={(v) => setF({ ...f, companyId: v })} />
        <SelectField className="col-md-3 mb-0" value={f.departmentId} placeholder="All departments" options={(departments.data || []).map((d) => ({ value: d.id, label: d.name }))} onChange={(v) => setF({ ...f, departmentId: v })} />
      </div>
      {f.jobId && <div className="alert alert-info py-2 small">Filtered to one job. <button className="btn btn-link btn-sm p-0" onClick={() => setF({ ...f, jobId: '' })}>Clear filter</button></div>}
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No applications" columns={[
          { key: 'studentName', label: 'Student', render: (a) => <Link to={`/officer/applications/${a.id}`}>{a.studentName}</Link> },
          { key: 'registrationNumber', label: 'Reg. No' }, { key: 'departmentName', label: 'Department' },
          { key: 'jobTitle', label: 'Job' }, { key: 'companyName', label: 'Company' }, { key: 'cgpa', label: 'CGPA' },
          { key: 'matchPercentage', label: 'Match', render: (a) => (a.matchPercentage != null ? `${a.matchPercentage}%` : '-') },
          { key: 'status', label: 'Status', render: (a) => <StatusBadge status={a.status} /> },
          { key: 'appliedAt', label: 'Applied', sortKey: 'appliedAt', render: (a) => fmtDateTime(a.appliedAt) },
        ]} />
      </div></div>
    </>
  );
}
