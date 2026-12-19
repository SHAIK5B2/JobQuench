import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { ConfirmModal, Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, SubmitButton, TextField } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime, pretty } from '../../utils/format';

export const ROLES = ['STUDENT', 'RECRUITER', 'PLACEMENT_OFFICER', 'ADMIN', 'ALUMNI'];
const PASSWORD_HINT = 'At least 8 characters with upper-case, lower-case, a digit and a special character.';
const strong = (p) => p.length >= 8 && /[a-z]/.test(p) && /[A-Z]/.test(p) && /\d/.test(p) && /[^A-Za-z0-9]/.test(p);

export default function Users({ rolesView = false }) {
  const toast = useToast();
  const { user: me } = useAuth();
  const [f, setF] = useState({ q: '', role: '', status: '' });
  const list = usePagedList('/admin/users', f, { sort: 'createdAt,desc' });
  const [modal, setModal] = useState(null); // {kind, user}
  const [form, setForm] = useState({});
  const [errors, setErrors] = useState({});
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((x) => ({ ...x, [k]: v }));
  const close = () => setModal(null);

  const openModal = (kind, u) => {
    setErrors({});
    if (kind === 'create') setForm({ email: '', fullName: '', phone: '', password: '', role: 'STUDENT' });
    if (kind === 'edit') setForm({ fullName: u.fullName, phone: u.phone || '' });
    if (kind === 'roles') setForm({ roles: u.roles });
    if (kind === 'password') setForm({ newPassword: '' });
    setModal({ kind, user: u });
  };

  const submit = async (e) => {
    e.preventDefault();
    const er = {};
    const { kind, user } = modal;
    if (kind === 'create') {
      if (!/^\S+@\S+\.\S+$/.test(form.email)) er.email = 'Enter a valid email';
      if (!form.fullName.trim()) er.fullName = 'Name is required';
      if (!strong(form.password)) er.password = PASSWORD_HINT;
    }
    if (kind === 'edit' && !form.fullName.trim()) er.fullName = 'Name is required';
    if (kind === 'roles' && !form.roles.length) er.roles = 'Select at least one role';
    if (kind === 'password' && !strong(form.newPassword)) er.newPassword = PASSWORD_HINT;
    setErrors(er);
    if (Object.keys(er).length) return;
    setBusy(true);
    try {
      if (kind === 'create') await api.post('/admin/users', { ...form, phone: form.phone.trim() || null });
      if (kind === 'edit') await api.put(`/admin/users/${user.id}`, { fullName: form.fullName.trim(), phone: form.phone.trim() || null });
      if (kind === 'roles') await api.put(`/admin/users/${user.id}/roles`, { roles: form.roles });
      if (kind === 'password') await api.post(`/admin/users/${user.id}/reset-password`, { newPassword: form.newPassword });
      toast.success('Saved');
      close(); list.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const setStatus = async (u, status) => {
    try { await api.put(`/admin/users/${u.id}/status`, { status }); toast.success(`Account ${status.toLowerCase()}`); list.reload(); } catch (err) { toast.error(errorMessage(err)); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/admin/users/${del.id}`); toast.success('User deactivated'); setDel(null); list.reload(); }
    catch (err) { toast.error(errorMessage(err)); setDel(null); } finally { setBusy(false); }
  };
  const toggleRole = (r) => set('roles')(form.roles.includes(r) ? form.roles.filter((x) => x !== r) : [...form.roles, r]);
  const title = { create: 'Create user', edit: 'Edit user', roles: 'Assign roles', password: 'Reset password' };

  return (
    <>
      <PageHeader title={rolesView ? 'Roles & Permissions' : 'User Management'} subtitle={rolesView ? 'Assign roles to accounts. Access to every feature follows the role.' : 'Create, update and deactivate accounts.'}
        actions={!rolesView && <button className="btn btn-primary" onClick={() => openModal('create')}><i className="bi bi-plus-lg me-1" />Add user</button>} />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search name or email" /></div>
        <SelectField className="col-md-3 mb-0" value={f.role} placeholder="All roles" options={ROLES} onChange={(v) => setF({ ...f, role: v })} />
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={['ACTIVE', 'INACTIVE', 'SUSPENDED']} onChange={(v) => setF({ ...f, status: v })} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No users found" columns={[
          { key: 'fullName', label: 'Name' }, { key: 'email', label: 'Email' },
          { key: 'roles', label: 'Roles', render: (u) => u.roles.map((r) => <span key={r} className="badge text-bg-light border me-1">{pretty(r)}</span>) },
          { key: 'status', label: 'Status', render: (u) => <StatusBadge status={u.status} /> },
          { key: 'lastLoginAt', label: 'Last login', render: (u) => fmtDateTime(u.lastLoginAt) },
          { key: 'actions', label: '', render: (u) => {
            const self = u.email === me?.email;
            return (
              <div className="btn-group btn-group-sm">
                {!rolesView && <button className="btn btn-outline-primary" onClick={() => openModal('edit', u)}>Edit</button>}
                <button className="btn btn-outline-secondary" onClick={() => openModal('roles', u)}>Roles</button>
                {!rolesView && <button className="btn btn-outline-secondary" onClick={() => openModal('password', u)}>Password</button>}
                {!rolesView && <button className={`btn btn-outline-${u.status === 'ACTIVE' ? 'warning' : 'success'}`} disabled={self} onClick={() => setStatus(u, u.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE')}>{u.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}</button>}
                {!rolesView && <button className="btn btn-outline-danger" disabled={self} title="Delete (deactivates the account)" onClick={() => setDel(u)}><i className="bi bi-trash" /></button>}
              </div>
            );
          } },
        ]} />
      </div></div>

      <Modal show={!!modal} title={modal ? `${title[modal.kind]}${modal.user ? `: ${modal.user.fullName}` : ''}` : ''} onClose={close}>
        {modal && (
          <form onSubmit={submit}>
            {modal.kind === 'create' && (
              <>
                <TextField label="Email" type="email" required value={form.email} error={errors.email} onChange={set('email')} />
                <TextField label="Full name" required value={form.fullName} error={errors.fullName} onChange={set('fullName')} />
                <TextField label="Phone" value={form.phone} error={errors.phone} onChange={set('phone')} />
                <TextField label="Password" type="password" required value={form.password} error={errors.password} help={PASSWORD_HINT} onChange={set('password')} autoComplete="new-password" />
                <SelectField label="Role" required value={form.role} options={ROLES} onChange={set('role')} />
              </>
            )}
            {modal.kind === 'edit' && (
              <>
                <TextField label="Full name" required value={form.fullName} error={errors.fullName} onChange={set('fullName')} />
                <TextField label="Phone" value={form.phone} error={errors.phone} onChange={set('phone')} />
              </>
            )}
            {modal.kind === 'roles' && (
              <div className="mb-3">
                {ROLES.map((r) => <div className="form-check" key={r}><input id={`r-${r}`} className="form-check-input" type="checkbox" checked={form.roles.includes(r)} onChange={() => toggleRole(r)} /><label htmlFor={`r-${r}`} className="form-check-label">{pretty(r)}</label></div>)}
                {errors.roles && <div className="text-danger small">{errors.roles}</div>}
              </div>
            )}
            {modal.kind === 'password' && <TextField label="New password" type="password" required value={form.newPassword} error={errors.newPassword} help={PASSWORD_HINT} onChange={set('newPassword')} autoComplete="new-password" />}
            <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
          </form>
        )}
      </Modal>
      <ConfirmModal show={!!del} danger busy={busy} message={`Delete ${del?.fullName}? The account is deactivated and can no longer sign in; its history is kept.`} confirmText="Delete" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
