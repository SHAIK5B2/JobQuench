import { useRef, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import api, { errorMessage, fieldErrors } from '../../api/client';
import AuthShell from '../../components/AuthShell';
import { Loader, SelectField, SubmitButton, TextField } from '../../components/ui';
import useFetch from '../../hooks/useFetch';

const ROLES = [
  { value: 'STUDENT', icon: 'mortarboard', title: 'Student', text: 'Apply to jobs and drives' },
  { value: 'RECRUITER', icon: 'building', title: 'Recruiter', text: 'Post jobs and hire' },
  { value: 'ALUMNI', icon: 'people', title: 'Alumni', text: 'Mentor and refer' },
];
const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/;

/** Radio group drawn as three cards; arrow keys move the choice like a native radio group. */
function RoleChoice({ value, onChange }) {
  const refs = useRef([]);
  const onKeyDown = (e) => {
    const i = ROLES.findIndex((r) => r.value === value);
    let next = null;
    if (e.key === 'ArrowRight' || e.key === 'ArrowDown') next = (i + 1) % ROLES.length;
    else if (e.key === 'ArrowLeft' || e.key === 'ArrowUp') next = (i - 1 + ROLES.length) % ROLES.length;
    if (next === null) return;
    e.preventDefault();
    onChange(ROLES[next].value);
    refs.current[next]?.focus();
  };
  return (
    <div className="mb-3">
      <div className="form-label" id="role-label">I am a</div>
      <div className="choice-grid" role="radiogroup" aria-labelledby="role-label" onKeyDown={onKeyDown}>
        {ROLES.map((r, i) => (
          <button key={r.value} type="button" role="radio" ref={(el) => { refs.current[i] = el; }} className="choice"
            aria-checked={value === r.value} tabIndex={value === r.value ? 0 : -1} onClick={() => onChange(r.value)}>
            <i className={`bi bi-${r.icon}`} aria-hidden="true" />
            <b>{r.title}</b>
            <small>{r.text}</small>
          </button>
        ))}
      </div>
    </div>
  );
}

export default function Register() {
  const departments = useFetch('/lookups/departments');
  const prefill = useLocation().state || {};
  const [form, setForm] = useState({
    role: 'STUDENT', fullName: prefill.fullName || '', email: prefill.email || '', phone: '', password: '', confirm: '',
    registrationNumber: '', departmentId: '', graduationYear: '', companyName: '', currentCompany: '', currentJobRole: '',
  });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [done, setDone] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));

  const validate = () => {
    const e = {};
    if (!form.fullName.trim()) e.fullName = 'Full name is required';
    if (!/^\S+@\S+\.\S+$/.test(form.email)) e.email = 'Enter a valid email address';
    if (!PASSWORD_RE.test(form.password)) e.password = 'Use 8-72 characters with at least one letter and one digit';
    if (form.password !== form.confirm) e.confirm = 'Passwords do not match';
    if (form.phone && !/^[0-9+\-\s()]{7,20}$/.test(form.phone)) e.phone = 'Enter a valid phone number';
    if (form.role === 'STUDENT') {
      if (!form.registrationNumber.trim()) e.registrationNumber = 'Registration number is required';
      if (!form.departmentId) e.departmentId = 'Select your department';
      if (!form.graduationYear) e.graduationYear = 'Graduation year is required';
    }
    if (form.role === 'RECRUITER' && !form.companyName.trim()) e.companyName = 'Company name is required';
    if (form.role === 'ALUMNI') {
      if (!form.graduationYear) e.graduationYear = 'Graduation year is required';
    }
    return e;
  };

  const submit = async (ev) => {
    ev.preventDefault();
    setError('');
    const e = validate();
    setErrors(e);
    if (Object.keys(e).length) return;
    setBusy(true);
    try {
      const body = {
        role: form.role, fullName: form.fullName.trim(), email: form.email.trim(), password: form.password,
        phone: form.phone.trim() || null,
        registrationNumber: form.role === 'STUDENT' ? form.registrationNumber.trim() : null,
        departmentId: form.departmentId ? Number(form.departmentId) : null,
        graduationYear: form.graduationYear ? Number(form.graduationYear) : null,
        companyName: form.role === 'RECRUITER' ? form.companyName.trim() : null,
        currentCompany: form.role === 'ALUMNI' ? form.currentCompany.trim() || null : null,
        currentJobRole: form.role === 'ALUMNI' ? form.currentJobRole.trim() || null : null,
      };
      const { data } = await api.post('/auth/register', body);
      setDone(data);
    } catch (err) {
      setErrors(fieldErrors(err));
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (done) {
    return (
      <AuthShell title="You are registered" pageTitle="Registration complete">
        <div className="empty-state p-0 text-start">
          <div className="ico mb-3 mx-0" aria-hidden="true" style={{ color: 'var(--tone-good)', borderStyle: 'solid' }}><i className="bi bi-check2-circle" /></div>
          <p className="mx-0" role="status">{done.message}</p>
          <Link to="/login" className="btn btn-primary">Go to sign in</Link>
        </div>
      </AuthShell>
    );
  }

  const deptOptions = (departments.data || []).map((d) => ({ value: d.id, label: `${d.name} (${d.code})` }));
  const years = Array.from({ length: 12 }, (_, i) => new Date().getFullYear() - 6 + i);

  return (
    <AuthShell wide title="Create your account" pageTitle="Create an account"
      subtitle="Placement officers and administrators are created by the administrator."
      footer={<>Already registered? <Link to="/login">Sign in</Link></>}>
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {departments.loading && <Loader />}
      <form onSubmit={submit}>
        <RoleChoice value={form.role} onChange={set('role')} />
        <div className="row">
          <TextField className="col-md-6" label="Full name" required value={form.fullName} error={errors.fullName} onChange={set('fullName')} />
          <TextField className="col-md-6" label="Phone" value={form.phone} error={errors.phone} onChange={set('phone')} />
        </div>
        <TextField label="Email" type="email" required value={form.email} error={errors.email} autoComplete="username" onChange={set('email')} />
        <div className="row">
          <TextField className="col-md-6" label="Password" type="password" required value={form.password} error={errors.password}
            autoComplete="new-password" onChange={set('password')} />
          <TextField className="col-md-6" label="Confirm password" type="password" required value={form.confirm} error={errors.confirm}
            autoComplete="new-password" onChange={set('confirm')} />
        </div>

        {form.role === 'STUDENT' && (
          <div className="row">
            <SelectField className="col-12" label="Department" required placeholder="Select department" value={form.departmentId}
              options={deptOptions} error={errors.departmentId} onChange={set('departmentId')} />
            <TextField className="col-md-6" label="Registration number" required value={form.registrationNumber} error={errors.registrationNumber} onChange={set('registrationNumber')} />
            <SelectField className="col-md-6" label="Graduation year" required placeholder="Select year" value={form.graduationYear}
              options={years.map((y) => ({ value: y, label: String(y) }))} error={errors.graduationYear} onChange={set('graduationYear')} />
          </div>
        )}
        {form.role === 'RECRUITER' && (
          <TextField label="Company name" required value={form.companyName} error={errors.companyName}
            help="New companies are verified by the placement office before jobs can be published." onChange={set('companyName')} />
        )}
        {form.role === 'ALUMNI' && (
          <div className="row">
            <SelectField className="col-md-6" label="Department" placeholder="Select department" value={form.departmentId}
              options={deptOptions} onChange={set('departmentId')} />
            <SelectField className="col-md-6" label="Graduation year" required placeholder="Select year" value={form.graduationYear}
              options={years.map((y) => ({ value: y, label: String(y) }))} error={errors.graduationYear} onChange={set('graduationYear')} />
            <TextField className="col-md-6" label="Current company" value={form.currentCompany} onChange={set('currentCompany')} />
            <TextField className="col-md-6" label="Current job role" value={form.currentJobRole} onChange={set('currentJobRole')} />
          </div>
        )}
        <SubmitButton busy={busy} className="btn-primary w-100">Create account</SubmitButton>
      </form>
    </AuthShell>
  );
}
