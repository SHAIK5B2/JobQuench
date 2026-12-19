import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { ConfirmModal, DataTable, Modal, PagedTable, PageHeader, SearchInput, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate, fmtTime, pretty, toLocalInput } from '../../utils/format';
import { DRIVE_TYPES } from '../../utils/transitions';

const BLANK = { name: '', companyId: '', jobRole: '', driveType: 'PLACEMENT_DRIVE', driveDate: '', startTime: '', endTime: '', venue: '', minCgpa: '', maxBacklogs: '', graduationYear: '', eligibilityNotes: '', registrationDeadline: '', description: '' };

export default function Drives() {
  const toast = useToast();
  const companies = useFetch('/lookups/companies');
  const [f, setF] = useState({ q: '', type: '', upcomingOnly: '' });
  const list = usePagedList('/drives', f);
  const [edit, setEdit] = useState(null);
  const [form, setForm] = useState(BLANK);
  const [errors, setErrors] = useState({});
  const [del, setDel] = useState(null);
  const [regs, setRegs] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((x) => ({ ...x, [k]: v }));

  const open = (d) => {
    setErrors({});
    setForm(d ? {
      name: d.name, companyId: d.companyId || '', jobRole: d.jobRole || '', driveType: d.driveType, driveDate: d.driveDate || '', startTime: fmtTime(d.startTime) === '-' ? '' : fmtTime(d.startTime),
      endTime: fmtTime(d.endTime) === '-' ? '' : fmtTime(d.endTime), venue: d.venue || '', minCgpa: d.minCgpa ?? '', maxBacklogs: d.maxBacklogs ?? '', graduationYear: d.graduationYear ?? '',
      eligibilityNotes: d.eligibilityNotes || '', registrationDeadline: toLocalInput(d.registrationDeadline), description: d.description || '',
    } : BLANK);
    setEdit(d || {});
  };

  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.name.trim()) er.name = 'Name is required';
    if (!form.driveDate) er.driveDate = 'Date is required';
    if (form.startTime && form.endTime && form.endTime <= form.startTime) er.endTime = 'End time must be after start time';
    if (form.registrationDeadline && form.driveDate && form.registrationDeadline.slice(0, 10) > form.driveDate) er.registrationDeadline = 'Registration must close on or before the drive date';
    setErrors(er);
    if (Object.keys(er).length) return;
    const n = (v) => (v === '' ? null : Number(v));
    const s = (v) => (v && String(v).trim() ? String(v).trim() : null);
    const body = {
      name: form.name.trim(), companyId: n(form.companyId), jobRole: s(form.jobRole), driveType: form.driveType, driveDate: form.driveDate,
      startTime: form.startTime ? `${form.startTime}:00` : null, endTime: form.endTime ? `${form.endTime}:00` : null, venue: s(form.venue),
      minCgpa: n(form.minCgpa), maxBacklogs: n(form.maxBacklogs), graduationYear: n(form.graduationYear), eligibilityNotes: s(form.eligibilityNotes),
      registrationDeadline: form.registrationDeadline ? `${form.registrationDeadline}:00` : null, description: s(form.description),
    };
    setBusy(true);
    try {
      if (edit.id) await api.put(`/drives/${edit.id}`, body); else await api.post('/drives', body);
      toast.success('Drive saved'); setEdit(null); list.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/drives/${del.id}`); toast.success('Drive deleted'); setDel(null); list.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };

  const showRegs = async (d) => {
    try { const r = await api.get(`/drives/${d.id}/registrations`); setRegs({ drive: d, rows: r.data }); } catch (err) { toast.error(errorMessage(err)); }
  };
  const mark = async (row, attended) => {
    try {
      await api.put(`/drives/${regs.drive.id}/registrations/${row.studentId}/attendance`, { attended });
      setRegs((r) => ({ ...r, rows: r.rows.map((x) => (x.studentId === row.studentId ? { ...x, attended } : x)) }));
    } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <>
      <PageHeader title="Placement Drives" subtitle="Schedule drives and track registrations and attendance." actions={<button className="btn btn-primary" onClick={() => open(null)}><i className="bi bi-plus-lg me-1" />Schedule drive</button>} />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search drives" /></div>
        <SelectField className="col-md-3 mb-0" value={f.type} placeholder="All types" options={DRIVE_TYPES} onChange={(v) => setF({ ...f, type: v })} />
        <div className="col-md-3 d-flex align-items-center"><div className="form-check"><input id="up" className="form-check-input" type="checkbox" checked={!!f.upcomingOnly} onChange={(e) => setF({ ...f, upcomingOnly: e.target.checked })} /><label htmlFor="up" className="form-check-label">Upcoming only</label></div></div>
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No drives scheduled" columns={[
          { key: 'name', label: 'Drive', sortKey: 'name' }, { key: 'companyName', label: 'Company', render: (d) => d.companyName || '-' },
          { key: 'driveType', label: 'Type', render: (d) => pretty(d.driveType) },
          { key: 'driveDate', label: 'Date', sortKey: 'driveDate', render: (d) => `${fmtDate(d.driveDate)} ${fmtTime(d.startTime) !== '-' ? fmtTime(d.startTime) : ''}` },
          { key: 'venue', label: 'Venue' }, { key: 'registrationCount', label: 'Registered' },
          { key: 'actions', label: '', render: (d) => (
            <div className="btn-group btn-group-sm">
              <button className="btn btn-outline-secondary" onClick={() => showRegs(d)}>Registrations</button>
              <button className="btn btn-outline-primary" onClick={() => open(d)}>Edit</button>
              <button className="btn btn-outline-danger" onClick={() => setDel(d)}><i className="bi bi-trash" /></button>
            </div>
          ) },
        ]} />
      </div></div>

      <Modal show={!!edit} size="lg" title={edit?.id ? 'Edit drive' : 'Schedule drive'} onClose={() => setEdit(null)}>
        <form onSubmit={save}>
          <div className="row">
            <TextField className="col-md-8" label="Name" required value={form.name} error={errors.name} onChange={set('name')} />
            <SelectField className="col-md-4" label="Type" required value={form.driveType} options={DRIVE_TYPES} onChange={set('driveType')} />
            <SelectField className="col-md-6" label="Company" value={form.companyId} placeholder="None" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={set('companyId')} />
            <TextField className="col-md-6" label="Job role" value={form.jobRole} onChange={set('jobRole')} />
            <TextField className="col-md-4" label="Date" type="date" required value={form.driveDate} error={errors.driveDate} onChange={set('driveDate')} />
            <TextField className="col-md-4" label="Start" type="time" value={form.startTime} onChange={set('startTime')} />
            <TextField className="col-md-4" label="End" type="time" value={form.endTime} error={errors.endTime} onChange={set('endTime')} />
            <TextField className="col-md-6" label="Venue" value={form.venue} onChange={set('venue')} />
            <TextField className="col-md-6" label="Registration deadline" type="datetime-local" value={form.registrationDeadline} error={errors.registrationDeadline} onChange={set('registrationDeadline')} />
            <TextField className="col-md-4" label="Min CGPA" type="number" step="0.01" min="0" max="10" value={form.minCgpa} onChange={set('minCgpa')} />
            <TextField className="col-md-4" label="Max backlogs" type="number" min="0" value={form.maxBacklogs} onChange={set('maxBacklogs')} />
            <TextField className="col-md-4" label="Graduation year" type="number" value={form.graduationYear} onChange={set('graduationYear')} />
          </div>
          <TextArea label="Eligibility notes" rows={2} value={form.eligibilityNotes} onChange={set('eligibilityNotes')} />
          <TextArea label="Description" value={form.description} onChange={set('description')} />
          <div className="text-end"><SubmitButton busy={busy}>Save drive</SubmitButton></div>
        </form>
      </Modal>

      <ConfirmModal show={!!del} danger busy={busy} message={`Delete drive "${del?.name}" and its registrations?`} confirmText="Delete" onConfirm={remove} onCancel={() => setDel(null)} />

      <Modal show={!!regs} size="lg" title={`Registrations: ${regs?.drive.name || ''}`} onClose={() => setRegs(null)}>
        {regs && <DataTable rows={regs.rows} emptyTitle="Nobody has registered yet" columns={[
          { key: 'studentName', label: 'Student' }, { key: 'registrationNumber', label: 'Reg. No' }, { key: 'departmentName', label: 'Department' }, { key: 'cgpa', label: 'CGPA' },
          { key: 'attended', label: 'Attended', render: (r) => (
            <div className="form-check form-switch m-0"><input type="checkbox" role="switch" className="form-check-input" checked={r.attended} onChange={(e) => mark(r, e.target.checked)} aria-label={`Attendance of ${r.studentName}`} /></div>
          ) },
        ]} />}
      </Modal>
    </>
  );
}
