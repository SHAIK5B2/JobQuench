import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, ConfirmModal, DataTable, Modal, PageHeader, SubmitButton, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

const BLANK = { label: '', startYear: '', endYear: '', current: false };

export default function AcademicYears() {
  const toast = useToast();
  const state = useFetch('/admin/academic-years');
  const [edit, setEdit] = useState(null);
  const [form, setForm] = useState(BLANK);
  const [errors, setErrors] = useState({});
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);

  const open = (y) => { setErrors({}); setForm(y ? { label: y.label, startYear: y.startYear, endYear: y.endYear, current: y.current } : BLANK); setEdit(y || {}); };
  const save = async (e) => {
    e.preventDefault();
    const er = {};
    const s = Number(form.startYear); const en = Number(form.endYear);
    if (!form.label.trim()) er.label = 'Label is required';
    if (!s || s < 1990 || s > 2100) er.startYear = 'Enter a year between 1990 and 2100';
    if (!en || en < 1990 || en > 2100) er.endYear = 'Enter a year between 1990 and 2100';
    else if (s && en < s) er.endYear = 'End year cannot be before start year';
    setErrors(er);
    if (Object.keys(er).length) return;
    setBusy(true);
    try {
      const body = { label: form.label.trim(), startYear: s, endYear: en, current: form.current };
      if (edit.id) await api.put(`/admin/academic-years/${edit.id}`, body); else await api.post('/admin/academic-years', body);
      toast.success('Academic year saved'); setEdit(null); state.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/admin/academic-years/${del.id}`); toast.success('Academic year removed'); setDel(null); state.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Academic Years" subtitle="Used to group placement statistics." actions={<button className="btn btn-primary" onClick={() => open(null)}><i className="bi bi-plus-lg me-1" />Add academic year</button>} />
      <div className="card border-0 shadow-sm"><div className="card-body">
        <Async state={state}>
          {(rows) => <DataTable rows={rows} emptyTitle="No academic years" columns={[
            { key: 'label', label: 'Label' }, { key: 'startYear', label: 'Start' }, { key: 'endYear', label: 'End' },
            { key: 'current', label: 'Current', render: (y) => (y.current ? <span className="badge text-bg-success">Current</span> : '-') },
            { key: 'actions', label: '', render: (y) => <div className="btn-group btn-group-sm"><button className="btn btn-outline-primary" onClick={() => open(y)}>Edit</button><button className="btn btn-outline-danger" onClick={() => setDel(y)}><i className="bi bi-trash" /></button></div> },
          ]} />}
        </Async>
      </div></div>
      <Modal show={!!edit} title={edit?.id ? 'Edit academic year' : 'Add academic year'} onClose={() => setEdit(null)}>
        <form onSubmit={save}>
          <TextField label="Label" required placeholder="2026-27" value={form.label} error={errors.label} onChange={(v) => setForm({ ...form, label: v })} />
          <div className="row">
            <TextField className="col-6" label="Start year" type="number" required value={form.startYear} error={errors.startYear} onChange={(v) => setForm({ ...form, startYear: v })} />
            <TextField className="col-6" label="End year" type="number" required value={form.endYear} error={errors.endYear} onChange={(v) => setForm({ ...form, endYear: v })} />
          </div>
          <div className="form-check form-switch mb-3"><input id="ycur" type="checkbox" role="switch" className="form-check-input" checked={form.current} onChange={(e) => setForm({ ...form, current: e.target.checked })} /><label htmlFor="ycur" className="form-check-label">Current academic year</label></div>
          <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
        </form>
      </Modal>
      <ConfirmModal show={!!del} danger busy={busy} message={`Remove academic year ${del?.label}?`} confirmText="Remove" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
