import { useState } from 'react';
import api, { errorMessage } from '../../api/client';
import { Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, SubmitButton } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate } from '../../utils/format';

export default function Recruiters() {
  const toast = useToast();
  const companies = useFetch('/lookups/companies');
  const [f, setF] = useState({ q: '', companyId: '', unassigned: '' });
  const list = usePagedList('/recruiters', f);
  const [target, setTarget] = useState(null);
  const [companyId, setCompanyId] = useState('');
  const [busy, setBusy] = useState(false);

  const assign = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.put(`/recruiters/${target.id}/company`, { companyId: companyId ? Number(companyId) : null });
      toast.success('Company assignment updated');
      setTarget(null); list.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const toggle = async (r) => {
    try {
      await api.patch(`/recruiters/${r.id}/status`, { status: r.accountStatus === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE' });
      toast.success('Account status updated'); list.reload();
    } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <>
      <PageHeader title="Recruiters" subtitle="Assign recruiter accounts to companies and manage their access." />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search by name or email" /></div>
        <SelectField className="col-md-3 mb-0" value={f.companyId} placeholder="All companies" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={(v) => setF({ ...f, companyId: v })} />
        <div className="col-md-3 d-flex align-items-center">
          <div className="form-check"><input className="form-check-input" id="unassigned" type="checkbox" checked={!!f.unassigned} onChange={(e) => setF({ ...f, unassigned: e.target.checked })} /><label htmlFor="unassigned" className="form-check-label">Unassigned only</label></div>
        </div>
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No recruiters found" columns={[
          { key: 'fullName', label: 'Name' }, { key: 'email', label: 'Email' }, { key: 'designation', label: 'Designation' },
          { key: 'companyName', label: 'Company', render: (r) => r.companyName || <span className="text-muted">Unassigned</span> },
          { key: 'accountStatus', label: 'Status', render: (r) => <StatusBadge status={r.accountStatus} /> },
          { key: 'createdAt', label: 'Joined', render: (r) => fmtDate(r.createdAt) },
          { key: 'actions', label: '', render: (r) => (
            <div className="btn-group btn-group-sm">
              <button className="btn btn-outline-primary" onClick={() => { setTarget(r); setCompanyId(r.companyId || ''); }}>Assign</button>
              <button className={`btn btn-outline-${r.accountStatus === 'ACTIVE' ? 'warning' : 'success'}`} onClick={() => toggle(r)}>{r.accountStatus === 'ACTIVE' ? 'Deactivate' : 'Activate'}</button>
            </div>
          ) },
        ]} />
      </div></div>
      <Modal show={!!target} title={`Assign ${target?.fullName || ''}`} onClose={() => setTarget(null)}>
        <form onSubmit={assign}>
          <SelectField label="Company" value={companyId} placeholder="Unassigned" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={setCompanyId} />
          <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
        </form>
      </Modal>
    </>
  );
}
