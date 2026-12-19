import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, ConfirmModal, DataTable, Modal, PageHeader, SubmitButton, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

export default function Departments() {
  const toast = useToast();
  const state = useFetch('/admin/departments');
  const [edit, setEdit] = useState(null);
  const [form, setForm] = useState({ code: '', name: '', active: true });
  const [errors, setErrors] = useState({});
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);

  const open = (d) => { setErrors({}); setForm(d ? { code: d.code, name: d.name, active: d.active } : { code: '', name: '', active: true }); setEdit(d || {}); };
  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.code.trim()) er.code = 'Code is required'; else if (form.code.length > 20) er.code = 'At most 20 characters';
    if (!form.name.trim()) er.name = 'Name is required';
    setErrors(er);
    if (Object.keys(er).length) return;
    setBusy(true);
    try {
      const body = { code: form.code.trim().toUpperCase(), name: form.name.trim(), active: form.active };
      if (edit.id) await api.put(`/admin/departments/${edit.id}`, body); else await api.post('/admin/departments', body);
      toast.success('Department saved'); setEdit(null); state.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/admin/departments/${del.id}`); toast.success('Department removed'); setDel(null); state.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Departments" subtitle="Academic departments used across profiles, jobs and reports." actions={<button className="btn btn-primary" onClick={() => open(null)}><i className="bi bi-plus-lg me-1" />Add department</button>} />
      <div className="card border-0 shadow-sm"><div className="card-body">
        <Async state={state}>
          {(rows) => <DataTable rows={rows} emptyTitle="No departments" columns={[
            { key: 'code', label: 'Code' }, { key: 'name', label: 'Name' },
            { key: 'active', label: 'Active', render: (d) => <span className={`badge text-bg-${d.active ? 'success' : 'secondary'}`}>{d.active ? 'Active' : 'Inactive'}</span> },
            { key: 'actions', label: '', render: (d) => <div className="btn-group btn-group-sm"><button className="btn btn-outline-primary" onClick={() => open(d)}>Edit</button><button className="btn btn-outline-danger" onClick={() => setDel(d)}><i className="bi bi-trash" /></button></div> },
          ]} />}
        </Async>
      </div></div>
      <Modal show={!!edit} title={edit?.id ? 'Edit department' : 'Add department'} onClose={() => setEdit(null)}>
        <form onSubmit={save}>
          <TextField label="Code" required value={form.code} error={errors.code} maxLength={20} onChange={(v) => setForm({ ...form, code: v })} />
          <TextField label="Name" required value={form.name} error={errors.name} onChange={(v) => setForm({ ...form, name: v })} />
          <div className="form-check form-switch mb-3"><input id="dact" type="checkbox" role="switch" className="form-check-input" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} /><label htmlFor="dact" className="form-check-label">Active</label></div>
          <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
        </form>
      </Modal>
      <ConfirmModal show={!!del} danger busy={busy} message={`Remove ${del?.name}? This fails if students, jobs or alumni still reference it.`} confirmText="Remove" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
