import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { ConfirmModal, Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';

const BLANK = { name: '', description: '', industry: '', website: '', location: '', companyEmail: '', contactPerson: '' };

export default function Companies() {
  const toast = useToast();
  const { hasRole } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const [f, setF] = useState({ q: '', status: '' });
  const list = usePagedList('/companies', f, { sort: 'createdAt,desc' });
  const [edit, setEdit] = useState(null);
  const [form, setForm] = useState(BLANK);
  const [errors, setErrors] = useState({});
  const [verify, setVerify] = useState(null);
  const [remarks, setRemarks] = useState('');
  const [del, setDel] = useState(null);
  const [stats, setStats] = useState(null);
  const [busy, setBusy] = useState(false);

  const openEdit = (c) => {
    setErrors({});
    setForm(c ? { name: c.name, description: c.description || '', industry: c.industry || '', website: c.website || '', location: c.location || '', companyEmail: c.companyEmail || '', contactPerson: c.contactPerson || '' } : BLANK);
    setEdit(c || {});
  };
  const set = (k) => (v) => setForm((x) => ({ ...x, [k]: v }));

  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.name.trim()) er.name = 'Company name is required';
    if (form.website && !/^https?:\/\/\S+$/.test(form.website)) er.website = 'Website must start with http:// or https://';
    setErrors(er);
    if (Object.keys(er).length) return;
    const body = Object.fromEntries(Object.entries(form).map(([k, v]) => [k, v.trim() ? v.trim() : null]));
    setBusy(true);
    try {
      if (edit.id) await api.put(`/companies/${edit.id}`, body); else await api.post('/companies', body);
      toast.success('Company saved');
      setEdit(null);
      list.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const decide = async (approved) => {
    if (!approved && !remarks.trim()) { toast.error('Please give a reason for rejecting.'); return; }
    setBusy(true);
    try {
      await api.post(`/companies/${verify.id}/verify`, { approved, remarks: remarks.trim() || null });
      toast.success(approved ? 'Company approved' : 'Company rejected');
      setVerify(null); setRemarks('');
      list.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/companies/${del.id}`); toast.success('Company deleted'); setDel(null); list.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };

  const showStats = async (c) => {
    try { const r = await api.get(`/companies/${c.id}/stats`); setStats({ company: c, data: r.data }); } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <>
      <PageHeader title="Companies" subtitle="Verify and manage recruiting companies." actions={<button className="btn btn-primary" onClick={() => openEdit(null)}><i className="bi bi-plus-lg me-1" />Add company</button>} />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search companies" /></div>
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={['PENDING', 'APPROVED', 'REJECTED']} onChange={(v) => setF({ ...f, status: v })} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No companies" columns={[
          { key: 'name', label: 'Company', sortKey: 'name', render: (c) => <button className="btn btn-link p-0" onClick={() => showStats(c)}>{c.name}</button> },
          { key: 'industry', label: 'Industry' }, { key: 'location', label: 'Location' },
          { key: 'status', label: 'Status', render: (c) => <StatusBadge status={c.status} /> },
          { key: 'recruiterCount', label: 'Recruiters' }, { key: 'jobCount', label: 'Jobs' },
          { key: 'actions', label: '', render: (c) => (
            <div className="btn-group btn-group-sm">
              {c.status !== 'APPROVED' && <button className="btn btn-outline-success" onClick={() => { setVerify(c); setRemarks(''); }}>Review</button>}
              <button className="btn btn-outline-primary" onClick={() => openEdit(c)}>Edit</button>
              {isAdmin && <button className="btn btn-outline-danger" onClick={() => setDel(c)}><i className="bi bi-trash" /></button>}
            </div>
          ) },
        ]} />
      </div></div>

      <Modal show={!!edit} title={edit?.id ? 'Edit company' : 'Add company'} onClose={() => setEdit(null)} size="lg">
        <form onSubmit={save}>
          <TextField label="Name" required value={form.name} error={errors.name} onChange={set('name')} />
          <TextArea label="Description" value={form.description} onChange={set('description')} />
          <div className="row">
            <TextField className="col-md-6" label="Industry" value={form.industry} onChange={set('industry')} />
            <TextField className="col-md-6" label="Location" value={form.location} onChange={set('location')} />
            <TextField className="col-md-6" label="Website" value={form.website} error={errors.website} onChange={set('website')} />
            <TextField className="col-md-6" label="Company email" type="email" value={form.companyEmail} error={errors.companyEmail} onChange={set('companyEmail')} />
            <TextField className="col-md-6" label="Contact person" value={form.contactPerson} onChange={set('contactPerson')} />
          </div>
          <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
        </form>
      </Modal>

      <Modal show={!!verify} title={`Review ${verify?.name || ''}`} onClose={() => setVerify(null)}
        footer={<><button className="btn btn-danger" disabled={busy} onClick={() => decide(false)}>Reject</button><button className="btn btn-success" disabled={busy} onClick={() => decide(true)}>Approve</button></>}>
        <p className="small text-muted mb-2">{verify?.description || 'No description provided.'}</p>
        <TextArea label="Remarks (required when rejecting)" value={remarks} onChange={setRemarks} />
      </Modal>

      <ConfirmModal show={!!del} danger busy={busy} message={`Delete ${del?.name}? This is only possible when it has no jobs or placements.`} confirmText="Delete" onConfirm={remove} onCancel={() => setDel(null)} />

      <Modal show={!!stats} title={stats?.company.name} onClose={() => setStats(null)} size="lg">
        {stats && (
          <>
            <div className="row g-2 text-center mb-3">
              {[['Jobs', stats.data.totalJobs], ['Open', stats.data.openJobs], ['Applications', stats.data.totalApplications], ['Selected', stats.data.selected], ['Placements', stats.data.placements]].map(([l, v]) => (
                <div className="col" key={l}><div className="border rounded p-2"><div className="fs-4 fw-bold">{v}</div><div className="small text-muted">{l}</div></div></div>
              ))}
            </div>
            <ul className="list-group">
              {stats.data.history.map((h) => <li key={h.jobId} className="list-group-item d-flex justify-content-between"><span>{h.title}</span><span className="text-muted small">{h.applications} applications · {h.placements} placed</span></li>)}
              {!stats.data.history.length && <li className="list-group-item text-muted">No recruitment history yet.</li>}
            </ul>
            <div className="mt-3"><Link to={`/officer/jobs?companyId=${stats.company.id}`}>View jobs</Link></div>
          </>
        )}
      </Modal>
    </>
  );
}
