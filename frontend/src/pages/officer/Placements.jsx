import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { ConfirmModal, Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate, fmtLpa } from '../../utils/format';

const STATUSES = ['OFFERED', 'ACCEPTED', 'DECLINED', 'JOINED'];
const BLANK = { student: null, companyId: '', jobRole: '', salaryPackage: '', offerDate: '', joiningDate: '', status: 'OFFERED', remarks: '' };

function StudentPicker({ value, onPick, error }) {
  const [q, setQ] = useState('');
  const res = useFetch('/students', { q, size: 6 }, { enabled: q.trim().length >= 2 });
  if (value) return <div className="mb-3"><label className="form-label fw-medium">Student *</label><div className="d-flex justify-content-between border rounded p-2"><span>{value.fullName} <span className="text-muted small">({value.registrationNumber})</span></span><button type="button" className="btn btn-sm btn-link p-0" onClick={() => onPick(null)}>Change</button></div></div>;
  return (
    <div className="mb-3">
      <label className="form-label fw-medium">Student *</label>
      <SearchInput value={q} onChange={setQ} placeholder="Type name or registration number" />
      {error && <div className="text-danger small mt-1">{error}</div>}
      <div className="list-group mt-1">
        {(res.data?.content || []).map((s) => <button type="button" key={s.id} className="list-group-item list-group-item-action" onClick={() => onPick(s)}>{s.fullName} <span className="text-muted small">{s.registrationNumber} · {s.departmentName}</span></button>)}
      </div>
    </div>
  );
}

export default function Placements() {
  const toast = useToast();
  const companies = useFetch('/lookups/companies');
  const departments = useFetch('/lookups/departments');
  const [f, setF] = useState({ q: '', status: '', companyId: '', departmentId: '' });
  const list = usePagedList('/placements', f, { sort: 'createdAt,desc' });
  const [edit, setEdit] = useState(null);
  const [form, setForm] = useState(BLANK);
  const [errors, setErrors] = useState({});
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((x) => ({ ...x, [k]: v }));

  const open = (p) => {
    setErrors({});
    setForm(p ? { student: { id: p.studentId, fullName: p.studentName, registrationNumber: p.registrationNumber }, companyId: p.companyId, jobRole: p.jobRole, salaryPackage: p.salaryPackage ?? '', offerDate: p.offerDate || '', joiningDate: p.joiningDate || '', status: p.status, remarks: p.remarks || '' } : BLANK);
    setEdit(p || {});
  };
  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.student) er.student = 'Choose a student';
    if (!form.companyId) er.companyId = 'Choose a company';
    if (!form.jobRole.trim()) er.jobRole = 'Job role is required';
    if (form.salaryPackage !== '' && (Number(form.salaryPackage) < 0 || Number(form.salaryPackage) > 1000)) er.salaryPackage = 'Package must be between 0 and 1000 LPA';
    if (form.offerDate && form.joiningDate && form.joiningDate < form.offerDate) er.joiningDate = 'Joining date cannot precede the offer date';
    setErrors(er);
    if (Object.keys(er).length) return;
    const body = {
      studentId: form.student.id, companyId: Number(form.companyId), jobRole: form.jobRole.trim(), salaryPackage: form.salaryPackage === '' ? null : Number(form.salaryPackage),
      offerDate: form.offerDate || null, joiningDate: form.joiningDate || null, status: form.status, remarks: form.remarks.trim() || null,
    };
    setBusy(true);
    try {
      if (edit.id) await api.put(`/placements/${edit.id}`, body); else await api.post('/placements', body);
      toast.success('Placement saved'); setEdit(null); list.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/placements/${del.id}`); toast.success('Placement removed'); setDel(null); list.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Placement Records" subtitle="Offers and joinings across the campus." actions={<button className="btn btn-primary" onClick={() => open(null)}><i className="bi bi-plus-lg me-1" />Record placement</button>} />
      <div className="row g-2 mb-3">
        <div className="col-md-3"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Student or role" /></div>
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={STATUSES} onChange={(v) => setF({ ...f, status: v })} />
        <SelectField className="col-md-3 mb-0" value={f.companyId} placeholder="All companies" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={(v) => setF({ ...f, companyId: v })} />
        <SelectField className="col-md-3 mb-0" value={f.departmentId} placeholder="All departments" options={(departments.data || []).map((d) => ({ value: d.id, label: d.name }))} onChange={(v) => setF({ ...f, departmentId: v })} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No placements recorded" columns={[
          { key: 'studentName', label: 'Student' }, { key: 'departmentName', label: 'Department' }, { key: 'companyName', label: 'Company' },
          { key: 'jobRole', label: 'Role', sortKey: 'jobRole' }, { key: 'salaryPackage', label: 'Package', sortKey: 'salaryPackage', render: (p) => fmtLpa(p.salaryPackage) },
          { key: 'offerDate', label: 'Offer', sortKey: 'offerDate', render: (p) => fmtDate(p.offerDate) }, { key: 'status', label: 'Status', sortKey: 'status', render: (p) => <StatusBadge status={p.status} /> },
          { key: 'actions', label: '', render: (p) => <div className="btn-group btn-group-sm"><button className="btn btn-outline-primary" onClick={() => open(p)}>Edit</button><button className="btn btn-outline-danger" onClick={() => setDel(p)}><i className="bi bi-trash" /></button></div> },
        ]} />
      </div></div>

      <Modal show={!!edit} size="lg" title={edit?.id ? 'Edit placement' : 'Record placement'} onClose={() => setEdit(null)}>
        <form onSubmit={save}>
          {edit?.id ? <div className="mb-3"><strong>{form.student?.fullName}</strong> <span className="text-muted small">{form.student?.registrationNumber}</span></div> : <StudentPicker value={form.student} onPick={set('student')} error={errors.student} />}
          <div className="row">
            <SelectField className="col-md-6" label="Company" required value={form.companyId} error={errors.companyId} placeholder="Select company" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={set('companyId')} />
            <TextField className="col-md-6" label="Job role" required value={form.jobRole} error={errors.jobRole} onChange={set('jobRole')} />
            <TextField className="col-md-4" label="Package (LPA)" type="number" step="0.01" min="0" value={form.salaryPackage} error={errors.salaryPackage} onChange={set('salaryPackage')} />
            <TextField className="col-md-4" label="Offer date" type="date" value={form.offerDate} onChange={set('offerDate')} />
            <TextField className="col-md-4" label="Joining date" type="date" value={form.joiningDate} error={errors.joiningDate} onChange={set('joiningDate')} />
            <SelectField className="col-md-4" label="Status" required value={form.status} options={STATUSES} onChange={set('status')} />
          </div>
          <TextArea label="Remarks" rows={2} value={form.remarks} onChange={set('remarks')} />
          <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
        </form>
      </Modal>
      <ConfirmModal show={!!del} danger busy={busy} message={`Remove the placement record for ${del?.studentName}?`} confirmText="Remove" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
