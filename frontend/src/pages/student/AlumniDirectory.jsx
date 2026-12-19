import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { EmptyState, ErrorState, Loader, Modal, PageHeader, Pagination, SearchInput, SelectField, SubmitButton, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';

export function MentorshipModal({ alumni, onClose, onSent }) {
  const toast = useToast();
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const send = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.post('/mentorship', { alumniId: alumni.id, message: message.trim() });
      toast.success('Mentorship request sent');
      onSent?.();
      onClose();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  return (
    <Modal show={!!alumni} title={`Request mentorship from ${alumni?.fullName}`} onClose={onClose}>
      <form onSubmit={send}>
        <TextArea label="Message" required rows={4} value={message} maxLength={1000} help="Introduce yourself and say what you would like guidance on." onChange={setMessage} />
        <div className="text-end"><SubmitButton busy={busy} disabled={!message.trim()}>Send request</SubmitButton></div>
      </form>
    </Modal>
  );
}

export default function AlumniDirectory() {
  const [f, setF] = useState({ q: '', company: '', industry: '', jobRole: '', departmentId: '' });
  const filters = useFetch('/alumni/filters');
  const departments = useFetch('/lookups/departments');
  const list = usePagedList('/alumni', f, { size: 9 });
  const [target, setTarget] = useState(null);
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));
  const opts = (arr) => (arr || []).map((v) => ({ value: v, label: v }));

  return (
    <>
      <PageHeader title="Alumni Directory" subtitle="Learn from alumni and request mentorship." />
      <div className="row g-2 mb-3">
        <div className="col-md-3"><SearchInput value={f.q} onChange={set('q')} placeholder="Search alumni" /></div>
        <SelectField className="col-md-2 mb-0" value={f.company} placeholder="Company" options={opts(filters.data?.companies)} onChange={set('company')} />
        <SelectField className="col-md-2 mb-0" value={f.industry} placeholder="Industry" options={opts(filters.data?.industries)} onChange={set('industry')} />
        <SelectField className="col-md-2 mb-0" value={f.jobRole} placeholder="Role" options={opts(filters.data?.jobRoles)} onChange={set('jobRole')} />
        <SelectField className="col-md-3 mb-0" value={f.departmentId} placeholder="Department" options={(departments.data || []).map((d) => ({ value: d.id, label: d.code }))} onChange={set('departmentId')} />
      </div>
      {list.loading && !list.data ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : (
        list.data.content.length === 0 ? <EmptyState icon="people" title="No alumni found" /> : (
          <>
            <div className="row g-3">
              {list.data.content.map((a) => (
                <div className="col-md-6 col-xl-4" key={a.id}>
                  <div className="card border-0 shadow-sm h-100"><div className="card-body d-flex flex-column">
                    <h2 className="h6 mb-0"><Link to={`/student/alumni/${a.id}`} className="text-decoration-none">{a.fullName}</Link></h2>
                    <div className="text-muted small mb-2">{a.currentJobRole || 'Alumnus'}{a.currentCompany ? ` at ${a.currentCompany}` : ''}</div>
                    <div className="small mb-2">{a.departmentName} &middot; Class of {a.graduationYear}</div>
                    <div className="mb-3">{a.skills.slice(0, 4).map((s) => <span className="badge text-bg-light border me-1" key={s}>{s}</span>)}</div>
                    <div className="mt-auto d-flex justify-content-between">
                      <Link to={`/student/alumni/${a.id}`} className="btn btn-sm btn-outline-primary">Profile</Link>
                      <button className="btn btn-sm btn-primary" disabled={!a.openToMentorship} onClick={() => setTarget(a)}>{a.openToMentorship ? 'Request mentorship' : 'Not mentoring'}</button>
                    </div>
                  </div></div>
                </div>
              ))}
            </div>
            <Pagination page={list.data.page} totalPages={list.data.totalPages} totalElements={list.data.totalElements} size={list.data.size} onPage={list.setPage} />
          </>
        )
      )}
      {target && <MentorshipModal alumni={target} onClose={() => setTarget(null)} />}
    </>
  );
}
