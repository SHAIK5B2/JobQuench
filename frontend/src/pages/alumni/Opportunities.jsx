import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, ConfirmModal, EmptyState, Modal, PageHeader, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDate } from '../../utils/format';

const BLANK = { title: '', company: '', location: '', description: '', applyUrl: '' };

export default function Opportunities() {
  const toast = useToast();
  const { user } = useAuth();
  const state = useFetch('/alumni/opportunities');
  const [show, setShow] = useState(false);
  const [form, setForm] = useState(BLANK);
  const [errors, setErrors] = useState({});
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));

  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.title.trim()) er.title = 'Title is required';
    if (form.applyUrl && !/^https?:\/\/\S+$/.test(form.applyUrl)) er.applyUrl = 'Must start with http:// or https://';
    setErrors(er);
    if (Object.keys(er).length) return;
    const body = Object.fromEntries(Object.entries(form).map(([k, v]) => [k, v.trim() ? v.trim() : null]));
    setBusy(true);
    try { await api.post('/alumni/opportunities', body); toast.success('Opportunity posted'); setShow(false); setForm(BLANK); state.reload(); }
    catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/alumni/opportunities/${del.id}`); toast.success('Opportunity removed'); setDel(null); state.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Opportunities" subtitle="Referrals and openings shared by alumni." actions={<button className="btn btn-primary" onClick={() => { setErrors({}); setForm(BLANK); setShow(true); }}><i className="bi bi-plus-lg me-1" />Post opportunity</button>} />
      <Async state={state}>
        {(rows) => (rows.length === 0 ? <EmptyState icon="megaphone" title="No opportunities yet" text="Post the first one to help students." /> : (
          <div className="row g-3">
            {rows.map((o) => (
              <div className="col-md-6" key={o.id}>
                <div className="card h-100 border-0 shadow-sm"><div className="card-body">
                  <div className="d-flex justify-content-between"><h6 className="mb-1">{o.title}</h6>
                    {o.alumniName === user?.fullName && <button className="btn btn-sm btn-outline-danger" aria-label="Delete" onClick={() => setDel(o)}><i className="bi bi-trash" /></button>}
                  </div>
                  <div className="text-muted small mb-2">{[o.company, o.location].filter(Boolean).join(' · ') || 'Details not provided'}</div>
                  {o.description && <p className="small" style={{ whiteSpace: 'pre-wrap' }}>{o.description}</p>}
                  <div className="small text-muted">Shared by {o.alumniName} on {fmtDate(o.createdAt)}</div>
                  {o.applyUrl && <a className="btn btn-sm btn-outline-primary mt-2" href={o.applyUrl} target="_blank" rel="noopener noreferrer">Apply / learn more</a>}
                </div></div>
              </div>
            ))}
          </div>
        ))}
      </Async>
      <Modal show={show} title="Post opportunity" onClose={() => setShow(false)}>
        <form onSubmit={save}>
          <TextField label="Title" required value={form.title} error={errors.title} onChange={set('title')} />
          <div className="row"><TextField className="col-md-6" label="Company" value={form.company} onChange={set('company')} /><TextField className="col-md-6" label="Location" value={form.location} onChange={set('location')} /></div>
          <TextArea label="Description" rows={4} value={form.description} onChange={set('description')} />
          <TextField label="Application link" value={form.applyUrl} error={errors.applyUrl} placeholder="https://" onChange={set('applyUrl')} />
          <div className="text-end"><SubmitButton busy={busy}>Post</SubmitButton></div>
        </form>
      </Modal>
      <ConfirmModal show={!!del} danger busy={busy} message={`Remove "${del?.title}"?`} confirmText="Remove" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
