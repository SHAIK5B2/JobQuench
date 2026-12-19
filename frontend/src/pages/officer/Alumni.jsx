import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Card, ConfirmModal, DataTable, ErrorState, Loader, Modal, PageHeader, PagedTable, SearchInput, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate } from '../../utils/format';

function EditModal({ alumni, departments, onClose, onSaved }) {
  const toast = useToast();
  const [f, setF] = useState({
    fullName: alumni.fullName || '', graduationYear: alumni.graduationYear ?? '', departmentId: alumni.departmentId ?? '',
    currentCompany: alumni.currentCompany || '', currentJobRole: alumni.currentJobRole || '', industry: alumni.industry || '',
    experienceYears: alumni.experienceYears ?? '', careerJourney: alumni.careerJourney || '', interviewTips: alumni.interviewTips || '',
    linkedinUrl: alumni.linkedinUrl || '', openToMentorship: alumni.openToMentorship, skills: (alumni.skills || []).join(', '),
  });
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    const err = {};
    if (!f.fullName.trim()) err.fullName = 'Name is required';
    if (f.graduationYear && (f.graduationYear < 1980 || f.graduationYear > 2100)) err.graduationYear = 'Enter a year between 1980 and 2100';
    if (f.experienceYears !== '' && (f.experienceYears < 0 || f.experienceYears > 60)) err.experienceYears = 'Between 0 and 60';
    if (f.linkedinUrl && !/^https?:\/\/\S+$/.test(f.linkedinUrl)) err.linkedinUrl = 'Must be a valid http(s) URL';
    setErrors(err);
    if (Object.keys(err).length) return;
    setBusy(true);
    try {
      await api.put(`/alumni/${alumni.id}`, {
        fullName: f.fullName.trim(), graduationYear: f.graduationYear === '' ? null : Number(f.graduationYear),
        departmentId: f.departmentId ? Number(f.departmentId) : null, currentCompany: f.currentCompany.trim() || null,
        currentJobRole: f.currentJobRole.trim() || null, industry: f.industry.trim() || null,
        experienceYears: f.experienceYears === '' ? null : Number(f.experienceYears), careerJourney: f.careerJourney.trim() || null,
        interviewTips: f.interviewTips.trim() || null, linkedinUrl: f.linkedinUrl.trim() || null, openToMentorship: f.openToMentorship,
        skills: f.skills.split(',').map((s) => s.trim()).filter(Boolean),
      });
      toast.success('Alumni profile updated');
      onSaved();
    } catch (ex) {
      setErrors(fieldErrors(ex));
      toast.error(errorMessage(ex));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal show title={`Edit ${alumni.fullName}`} onClose={onClose} size="lg">
      <form onSubmit={submit}>
        <div className="row">
          <TextField className="col-md-6" label="Full name" required value={f.fullName} error={errors.fullName} onChange={set('fullName')} />
          <TextField className="col-md-3" label="Graduation year" type="number" value={f.graduationYear} error={errors.graduationYear} onChange={set('graduationYear')} />
          <TextField className="col-md-3" label="Experience (years)" type="number" value={f.experienceYears} error={errors.experienceYears} onChange={set('experienceYears')} />
          <SelectField className="col-md-6" label="Department" placeholder="None" value={f.departmentId} options={departments.map((d) => ({ value: d.id, label: d.name }))} onChange={set('departmentId')} />
          <TextField className="col-md-6" label="Industry" value={f.industry} onChange={set('industry')} />
          <TextField className="col-md-6" label="Current company" value={f.currentCompany} onChange={set('currentCompany')} />
          <TextField className="col-md-6" label="Current job role" value={f.currentJobRole} onChange={set('currentJobRole')} />
        </div>
        <TextField label="LinkedIn URL" value={f.linkedinUrl} error={errors.linkedinUrl} onChange={set('linkedinUrl')} />
        <TextField label="Skills" value={f.skills} help="Comma separated" onChange={set('skills')} />
        <TextArea label="Career journey" rows={3} value={f.careerJourney} onChange={set('careerJourney')} />
        <TextArea label="Interview tips" rows={3} value={f.interviewTips} onChange={set('interviewTips')} />
        <div className="form-check mb-3">
          <input id="mentor" type="checkbox" className="form-check-input" checked={f.openToMentorship} onChange={(e) => set('openToMentorship')(e.target.checked)} />
          <label htmlFor="mentor" className="form-check-label">Open to mentorship</label>
        </div>
        <div className="text-end"><SubmitButton busy={busy}>Save changes</SubmitButton></div>
      </form>
    </Modal>
  );
}

function Opportunities() {
  const toast = useToast();
  const state = useFetch('/alumni/opportunities');
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);

  const remove = async () => {
    setBusy(true);
    try {
      await api.delete(`/alumni/opportunities/${del.id}`);
      toast.success('Opportunity deleted');
      setDel(null);
      state.reload();
    } catch (e) {
      toast.error(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  if (state.loading && !state.data) return <Loader />;
  if (state.error) return <ErrorState message={state.error} onRetry={state.reload} />;
  return (
    <>
      <DataTable
        rows={state.data}
        emptyTitle="No opportunities posted"
        emptyText="Alumni can post referrals and openings from their own dashboard."
        columns={[
          { key: 'title', label: 'Title' },
          { key: 'company', label: 'Company' },
          { key: 'location', label: 'Location' },
          { key: 'alumniName', label: 'Posted by' },
          { key: 'createdAt', label: 'Posted', render: (r) => fmtDate(r.createdAt) },
          { key: 'applyUrl', label: 'Link', render: (r) => (r.applyUrl ? <a href={r.applyUrl} target="_blank" rel="noreferrer noopener">Open</a> : '-') },
          { key: 'a', label: '', render: (r) => <button className="btn btn-sm btn-outline-danger" onClick={() => setDel(r)}><i className="bi bi-trash" /></button> },
        ]}
      />
      <ConfirmModal show={!!del} danger busy={busy} title="Delete opportunity" message={`Delete "${del?.title}"?`} confirmText="Delete" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}

export default function OfficerAlumni() {
  const [tab, setTab] = useState('directory');
  const [filters, setFilters] = useState({ q: '', company: '', industry: '', departmentId: '' });
  const list = usePagedList('/alumni', filters, { size: 10 });
  const departments = useFetch('/lookups/departments');
  const options = useFetch('/alumni/filters');
  const [edit, setEdit] = useState(null);
  const set = (k) => (v) => setFilters((f) => ({ ...f, [k]: v }));

  return (
    <>
      <PageHeader title="Alumni Management" subtitle="Review and correct alumni profiles and moderate posted opportunities." />
      <ul className="nav nav-pills mb-3">
        <li className="nav-item"><button className={`nav-link ${tab === 'directory' ? 'active' : ''}`} onClick={() => setTab('directory')}>Directory</button></li>
        <li className="nav-item"><button className={`nav-link ${tab === 'opps' ? 'active' : ''}`} onClick={() => setTab('opps')}>Opportunities</button></li>
      </ul>
      <Card>
        {tab === 'directory' ? (
          <>
            <div className="row g-2 mb-3">
              <div className="col-md-4"><SearchInput value={filters.q} onChange={set('q')} placeholder="Search name, company or role" /></div>
              <div className="col-md-2">
                <select className="form-select" value={filters.company} onChange={(e) => set('company')(e.target.value)} aria-label="Company">
                  <option value="">All companies</option>{(options.data?.companies || []).map((c) => <option key={c}>{c}</option>)}
                </select>
              </div>
              <div className="col-md-3">
                <select className="form-select" value={filters.industry} onChange={(e) => set('industry')(e.target.value)} aria-label="Industry">
                  <option value="">All industries</option>{(options.data?.industries || []).map((c) => <option key={c}>{c}</option>)}
                </select>
              </div>
              <div className="col-md-3">
                <select className="form-select" value={filters.departmentId} onChange={(e) => set('departmentId')(e.target.value)} aria-label="Department">
                  <option value="">All departments</option>{(departments.data || []).map((d) => <option key={d.id} value={d.id}>{d.code}</option>)}
                </select>
              </div>
            </div>
            <PagedTable
              list={list}
              emptyTitle="No alumni found"
              columns={[
                { key: 'fullName', label: 'Name' },
                { key: 'graduationYear', label: 'Batch' },
                { key: 'departmentName', label: 'Department' },
                { key: 'currentCompany', label: 'Company' },
                { key: 'currentJobRole', label: 'Role' },
                { key: 'openToMentorship', label: 'Mentoring', render: (r) => (r.openToMentorship ? <span className="badge text-bg-success">Open</span> : <span className="badge text-bg-secondary">Closed</span>) },
                { key: 'a', label: '', render: (r) => <button className="btn btn-sm btn-outline-primary" onClick={() => setEdit(r)}><i className="bi bi-pencil" /> Edit</button> },
              ]}
            />
          </>
        ) : <Opportunities />}
      </Card>
      {edit && <EditModal alumni={edit} departments={departments.data || []} onClose={() => setEdit(null)} onSaved={() => { setEdit(null); list.reload(); }} />}
    </>
  );
}
