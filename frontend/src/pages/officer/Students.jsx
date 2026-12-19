import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, SubmitButton, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import useFetch from '../../hooks/useFetch';

const STATES = [
  { value: '', label: 'All students' },
  { value: 'PLACED', label: 'Placed' },
  { value: 'UNPLACED', label: 'Unplaced' },
  { value: 'SELECTED', label: 'Selected (offer pending)' },
];

export default function OfficerStudents() {
  const toast = useToast();
  const departments = useFetch('/lookups/departments');
  const [f, setF] = useState({ q: '', departmentId: '', graduationYear: '', state: '' });
  const url = f.state ? '/placements/students' : '/students';
  const filters = f.state ? { state: f.state, q: f.q, departmentId: f.departmentId } : { q: f.q, departmentId: f.departmentId, graduationYear: f.graduationYear };
  const list = usePagedList(url, filters, { size: 10 });
  const [target, setTarget] = useState(null);
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(false);

  const openToggle = (s) => { setTarget(s); setRemarks(''); };
  const save = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.put(`/students/${target.id}/eligibility`, { eligible: !target.placementEligible, remarks: remarks.trim() || null });
      toast.success(`${target.fullName} marked ${target.placementEligible ? 'ineligible' : 'eligible'}`);
      setTarget(null);
      list.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const years = Array.from({ length: 10 }, (_, i) => new Date().getFullYear() - 3 + i);
  const columns = [
    { key: 'registrationNumber', label: 'Reg. No', sortKey: 'registrationNumber' },
    { key: 'fullName', label: 'Name', sortKey: 'user.fullName', render: (s) => <Link to={`/officer/students/${s.id}`} className="fw-medium">{s.fullName}</Link> },
    { key: 'departmentName', label: 'Department' },
    { key: 'graduationYear', label: 'Year', sortKey: 'graduationYear' },
    { key: 'cgpa', label: 'CGPA', sortKey: 'cgpa' },
    { key: 'backlogCount', label: 'Backlogs' },
    { key: 'profileCompletion', label: 'Profile', sortKey: 'profileCompletion', render: (s) => (
      <div className="progress" style={{ minWidth: 70, height: 8 }} title={`${s.profileCompletion}%`}><div className="progress-bar" style={{ width: `${s.profileCompletion || 0}%` }} /></div>
    ) },
    { key: 'placed', label: 'Placement', render: (s) => <StatusBadge status={s.placed ? 'PLACED' : 'PENDING'} /> },
    { key: 'placementEligible', label: 'Eligible', render: (s) => (
      <div className="form-check form-switch m-0">
        <input className="form-check-input" type="checkbox" role="switch" checked={s.placementEligible} onChange={() => openToggle(s)} aria-label={`Eligibility of ${s.fullName}`} />
      </div>
    ) },
    { key: 'actions', label: '', render: (s) => <Link className="btn btn-sm btn-outline-primary" to={`/officer/students/${s.id}`}>View</Link> },
  ];

  return (
    <>
      <PageHeader title="Students" subtitle="Search students, check placement status and control placement eligibility" />
      <div className="row g-2 mb-3 align-items-end">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Name, email or registration number" /></div>
        <SelectField className="col-md-3 mb-0" placeholder="All departments" value={f.departmentId} onChange={(v) => setF({ ...f, departmentId: v })}
          options={(departments.data || []).map((d) => ({ value: d.id, label: d.name }))} />
        <SelectField className="col-md-2 mb-0" placeholder="Any year" value={f.graduationYear} disabled={!!f.state}
          onChange={(v) => setF({ ...f, graduationYear: v })} options={years.map((y) => ({ value: y, label: String(y) }))} />
        <SelectField className="col-md-3 mb-0" value={f.state} onChange={(v) => setF({ ...f, state: v })} options={STATES} />
      </div>
      <PagedTable list={list} columns={columns} emptyTitle="No students match" emptyText="Try different filters." />
      <Modal show={!!target} title="Change placement eligibility" onClose={() => setTarget(null)}>
        {target && (
          <form onSubmit={save}>
            <p>Mark <strong>{target.fullName}</strong> as <strong>{target.placementEligible ? 'INELIGIBLE' : 'ELIGIBLE'}</strong> for placements?</p>
            <TextArea label="Remarks (shown to the student)" rows={2} maxLength={500} value={remarks} onChange={setRemarks} />
            <div className="text-end"><SubmitButton busy={busy}>Confirm</SubmitButton></div>
          </form>
        )}
      </Modal>
    </>
  );
}
