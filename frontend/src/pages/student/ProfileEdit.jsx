import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, Card, PageHeader, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

const EMPLOYMENT = ['FULL_TIME', 'PART_TIME', 'INTERNSHIP', 'CONTRACT'];
const SKILL_CATEGORIES = ['TECHNICAL', 'LANGUAGE', 'SOFT', 'TOOL'];
const URL_RE = /^(https?:\/\/\S+)?$/;
const PHONE_RE = /^([0-9+\-\s()]{7,20})?$/;
const blank = (v) => (v === '' || v === undefined ? null : v);

function toForm(p) {
  return {
    fullName: p.fullName || '', phone: p.phone || '', registrationNumber: p.registrationNumber || '',
    departmentId: p.departmentId ? String(p.departmentId) : '', academicYearId: p.academicYearId ? String(p.academicYearId) : '',
    degree: p.degree || '', graduationYear: p.graduationYear ?? '', cgpa: p.cgpa ?? '', backlogCount: p.backlogCount ?? 0,
    linkedinUrl: p.linkedinUrl || '', githubUrl: p.githubUrl || '', portfolioUrl: p.portfolioUrl || '',
    preferredLocation: p.preferredLocation || '', preferredEmploymentType: p.preferredEmploymentType || '',
    skills: p.skills.map((s) => ({ name: s.name, category: s.category || 'TECHNICAL', proficiency: s.proficiency || 3 })),
    projects: p.projects.map((x) => ({ title: x.title, description: x.description || '', techStack: x.techStack || '', projectUrl: x.projectUrl || '' })),
    certifications: p.certifications.map((c) => ({ name: c.name, issuer: c.issuer || '', issueDate: c.issueDate || '', credentialUrl: c.credentialUrl || '', documentId: c.documentId })),
    experiences: p.experiences.map((e) => ({ type: e.type, organization: e.organization, jobRole: e.jobRole, startDate: e.startDate || '', endDate: e.endDate || '', description: e.description || '' })),
  };
}

function ListEditor({ title, items, onAdd, onRemove, addLabel, children, empty }) {
  return (
    <Card title={title} className="mb-3" actions={<button type="button" className="btn btn-sm btn-outline-primary" onClick={onAdd}><i className="bi bi-plus-lg me-1" />{addLabel}</button>}>
      {items.length === 0 && <div className="text-muted">{empty}</div>}
      {items.map((it, i) => (
        <div key={i} className="border rounded p-3 mb-3 position-relative">
          <button type="button" className="btn btn-sm btn-outline-danger position-absolute top-0 end-0 m-2" onClick={() => onRemove(i)} aria-label="Remove"><i className="bi bi-trash" /></button>
          {children(it, i)}
        </div>
      ))}
    </Card>
  );
}

function Form({ profile, departments, years }) {
  const navigate = useNavigate();
  const toast = useToast();
  const [f, setF] = useState(() => toForm(profile));
  const [errors, setErrors] = useState({});
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));
  const upd = (key, i, k, v) => setF((x) => ({ ...x, [key]: x[key].map((it, idx) => (idx === i ? { ...it, [k]: v } : it)) }));
  const add = (key, item) => setF((x) => ({ ...x, [key]: [...x[key], item] }));
  const remove = (key, i) => setF((x) => ({ ...x, [key]: x[key].filter((_, idx) => idx !== i) }));

  const validate = () => {
    const e = {};
    if (!f.fullName.trim()) e.fullName = 'Full name is required';
    if (!PHONE_RE.test(f.phone)) e.phone = 'Enter a valid phone number';
    if (!f.registrationNumber.trim()) e.registrationNumber = 'Registration number is required';
    if (!f.departmentId) e.departmentId = 'Select a department';
    if (!f.degree.trim()) e.degree = 'Degree is required';
    const gy = Number(f.graduationYear);
    if (!f.graduationYear || gy < 2000 || gy > 2100) e.graduationYear = 'Enter a year between 2000 and 2100';
    const c = Number(f.cgpa);
    if (f.cgpa === '' || isNaN(c) || c < 0 || c > 10) e.cgpa = 'CGPA must be between 0 and 10';
    const b = Number(f.backlogCount);
    if (f.backlogCount === '' || !Number.isInteger(b) || b < 0 || b > 50) e.backlogCount = 'Enter a whole number from 0 to 50';
    ['linkedinUrl', 'githubUrl', 'portfolioUrl'].forEach((k) => { if (!URL_RE.test(f[k])) e[k] = 'Must start with http:// or https://'; });
    f.skills.forEach((s, i) => { if (!s.name.trim()) e[`skills.${i}`] = 'Skill name is required'; });
    f.projects.forEach((p, i) => {
      if (!p.title.trim()) e[`projects.${i}.title`] = 'Title is required';
      if (!URL_RE.test(p.projectUrl)) e[`projects.${i}.url`] = 'Must start with http:// or https://';
    });
    f.certifications.forEach((c2, i) => {
      if (!c2.name.trim()) e[`certs.${i}.name`] = 'Name is required';
      if (c2.issueDate && new Date(c2.issueDate) > new Date()) e[`certs.${i}.date`] = 'Issue date cannot be in the future';
      if (!URL_RE.test(c2.credentialUrl)) e[`certs.${i}.url`] = 'Must start with http:// or https://';
    });
    f.experiences.forEach((x, i) => {
      if (!x.organization.trim()) e[`exp.${i}.org`] = 'Organization is required';
      if (!x.jobRole.trim()) e[`exp.${i}.role`] = 'Role is required';
      if (x.startDate && x.endDate && x.endDate < x.startDate) e[`exp.${i}.end`] = 'End date is before start date';
    });
    return e;
  };

  const submit = async (ev) => {
    ev.preventDefault();
    setError('');
    const e = validate();
    setErrors(e);
    if (Object.keys(e).length) { setError('Please fix the highlighted fields.'); window.scrollTo({ top: 0, behavior: 'smooth' }); return; }
    setBusy(true);
    try {
      await api.put('/students/me', {
        fullName: f.fullName.trim(), phone: blank(f.phone.trim()), registrationNumber: f.registrationNumber.trim(),
        departmentId: Number(f.departmentId), academicYearId: f.academicYearId ? Number(f.academicYearId) : null,
        degree: f.degree.trim(), graduationYear: Number(f.graduationYear), cgpa: Number(f.cgpa), backlogCount: Number(f.backlogCount),
        linkedinUrl: blank(f.linkedinUrl.trim()), githubUrl: blank(f.githubUrl.trim()), portfolioUrl: blank(f.portfolioUrl.trim()),
        preferredLocation: blank(f.preferredLocation.trim()), preferredEmploymentType: blank(f.preferredEmploymentType),
        skills: f.skills.map((s) => ({ name: s.name.trim(), category: s.category, proficiency: Number(s.proficiency) })),
        projects: f.projects.map((p) => ({ title: p.title.trim(), description: blank(p.description.trim()), techStack: blank(p.techStack.trim()), projectUrl: blank(p.projectUrl.trim()) })),
        certifications: f.certifications.map((c) => ({ name: c.name.trim(), issuer: blank(c.issuer.trim()), issueDate: blank(c.issueDate), credentialUrl: blank(c.credentialUrl.trim()), documentId: c.documentId || null })),
        experiences: f.experiences.map((x) => ({ type: x.type, organization: x.organization.trim(), jobRole: x.jobRole.trim(), startDate: blank(x.startDate), endDate: blank(x.endDate), description: blank(x.description.trim()) })),
      });
      toast.success('Profile saved');
      navigate('/student/profile');
    } catch (err) {
      setErrors(fieldErrors(err));
      setError(errorMessage(err));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } finally {
      setBusy(false);
    }
  };

  return (
    <form onSubmit={submit}>
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      <Card title="Personal & academic details" className="mb-3">
        <div className="row">
          <TextField className="col-md-6" label="Full name" required value={f.fullName} error={errors.fullName} onChange={set('fullName')} />
          <TextField className="col-md-6" label="Phone" value={f.phone} error={errors.phone} onChange={set('phone')} />
          <TextField className="col-md-6" label="Registration number" required value={f.registrationNumber} error={errors.registrationNumber} onChange={set('registrationNumber')} />
          <SelectField className="col-md-6" label="Department" required placeholder="Select department" value={f.departmentId} error={errors.departmentId}
            options={departments.map((d) => ({ value: d.id, label: `${d.name} (${d.code})` }))} onChange={set('departmentId')} />
          <TextField className="col-md-4" label="Degree" required placeholder="e.g. B.E" value={f.degree} error={errors.degree} onChange={set('degree')} />
          <SelectField className="col-md-4" label="Academic year" placeholder="Select academic year" value={f.academicYearId}
            options={years.map((y) => ({ value: y.id, label: y.label }))} onChange={set('academicYearId')} />
          <TextField className="col-md-4" label="Graduation year" type="number" required value={f.graduationYear} error={errors.graduationYear} onChange={set('graduationYear')} />
          <TextField className="col-md-6" label="CGPA (0-10)" type="number" step="0.01" min="0" max="10" required value={f.cgpa} error={errors.cgpa} onChange={set('cgpa')} />
          <TextField className="col-md-6" label="Number of backlogs" type="number" min="0" required value={f.backlogCount} error={errors.backlogCount} onChange={set('backlogCount')} />
        </div>
      </Card>
      <Card title="Links & preferences" className="mb-3">
        <div className="row">
          <TextField className="col-md-4" label="LinkedIn URL" value={f.linkedinUrl} error={errors.linkedinUrl} onChange={set('linkedinUrl')} />
          <TextField className="col-md-4" label="GitHub URL" value={f.githubUrl} error={errors.githubUrl} onChange={set('githubUrl')} />
          <TextField className="col-md-4" label="Portfolio URL" value={f.portfolioUrl} error={errors.portfolioUrl} onChange={set('portfolioUrl')} />
          <TextField className="col-md-6" label="Preferred job location" value={f.preferredLocation} onChange={set('preferredLocation')} />
          <SelectField className="col-md-6" label="Preferred employment type" placeholder="No preference" value={f.preferredEmploymentType} options={EMPLOYMENT} onChange={set('preferredEmploymentType')} />
        </div>
      </Card>

      <ListEditor title="Skills" items={f.skills} addLabel="Add skill" empty="Skills drive your job match score. Add the skills you have."
        onAdd={() => add('skills', { name: '', category: 'TECHNICAL', proficiency: 3 })} onRemove={(i) => remove('skills', i)}>
        {(s, i) => (
          <div className="row">
            <TextField className="col-md-5 mb-0" label="Skill" value={s.name} error={errors[`skills.${i}`]} onChange={(v) => upd('skills', i, 'name', v)} list="skill-suggestions" />
            <SelectField className="col-md-4 mb-0" label="Category" value={s.category} options={SKILL_CATEGORIES} onChange={(v) => upd('skills', i, 'category', v)} />
            <SelectField className="col-md-3 mb-0" label="Proficiency" value={s.proficiency} options={[1, 2, 3, 4, 5].map((n) => ({ value: n, label: `${n} / 5` }))} onChange={(v) => upd('skills', i, 'proficiency', v)} />
          </div>
        )}
      </ListEditor>

      <ListEditor title="Projects" items={f.projects} addLabel="Add project" empty="Describe academic or personal projects."
        onAdd={() => add('projects', { title: '', description: '', techStack: '', projectUrl: '' })} onRemove={(i) => remove('projects', i)}>
        {(p, i) => (
          <div className="row">
            <TextField className="col-md-6" label="Title" required value={p.title} error={errors[`projects.${i}.title`]} onChange={(v) => upd('projects', i, 'title', v)} />
            <TextField className="col-md-6" label="Tech stack" value={p.techStack} onChange={(v) => upd('projects', i, 'techStack', v)} />
            <TextField className="col-md-12" label="Project URL" value={p.projectUrl} error={errors[`projects.${i}.url`]} onChange={(v) => upd('projects', i, 'projectUrl', v)} />
            <TextArea className="col-12 mb-0" label="Description" value={p.description} onChange={(v) => upd('projects', i, 'description', v)} />
          </div>
        )}
      </ListEditor>

      <ListEditor title="Certifications" items={f.certifications} addLabel="Add certification" empty="Add certificates you have earned (upload the files under Resumes & Documents)."
        onAdd={() => add('certifications', { name: '', issuer: '', issueDate: '', credentialUrl: '', documentId: null })} onRemove={(i) => remove('certifications', i)}>
        {(c, i) => (
          <div className="row">
            <TextField className="col-md-6" label="Name" required value={c.name} error={errors[`certs.${i}.name`]} onChange={(v) => upd('certifications', i, 'name', v)} />
            <TextField className="col-md-6" label="Issuer" value={c.issuer} onChange={(v) => upd('certifications', i, 'issuer', v)} />
            <TextField className="col-md-4 mb-0" label="Issue date" type="date" value={c.issueDate} error={errors[`certs.${i}.date`]} onChange={(v) => upd('certifications', i, 'issueDate', v)} />
            <TextField className="col-md-8 mb-0" label="Credential URL" value={c.credentialUrl} error={errors[`certs.${i}.url`]} onChange={(v) => upd('certifications', i, 'credentialUrl', v)} />
          </div>
        )}
      </ListEditor>

      <ListEditor title="Internships & work experience" items={f.experiences} addLabel="Add experience" empty="Add internships or jobs you have done."
        onAdd={() => add('experiences', { type: 'INTERNSHIP', organization: '', jobRole: '', startDate: '', endDate: '', description: '' })} onRemove={(i) => remove('experiences', i)}>
        {(x, i) => (
          <div className="row">
            <SelectField className="col-md-4" label="Type" value={x.type} options={['INTERNSHIP', 'WORK']} onChange={(v) => upd('experiences', i, 'type', v)} />
            <TextField className="col-md-4" label="Organization" required value={x.organization} error={errors[`exp.${i}.org`]} onChange={(v) => upd('experiences', i, 'organization', v)} />
            <TextField className="col-md-4" label="Role" required value={x.jobRole} error={errors[`exp.${i}.role`]} onChange={(v) => upd('experiences', i, 'jobRole', v)} />
            <TextField className="col-md-6" label="Start date" type="date" value={x.startDate} onChange={(v) => upd('experiences', i, 'startDate', v)} />
            <TextField className="col-md-6" label="End date" type="date" value={x.endDate} error={errors[`exp.${i}.end`]} onChange={(v) => upd('experiences', i, 'endDate', v)} />
            <TextArea className="col-12 mb-0" label="Description" value={x.description} onChange={(v) => upd('experiences', i, 'description', v)} />
          </div>
        )}
      </ListEditor>

      <div className="d-flex gap-2 justify-content-end">
        <button type="button" className="btn btn-outline-secondary" onClick={() => navigate('/student/profile')}>Cancel</button>
        <SubmitButton busy={busy}>Save profile</SubmitButton>
      </div>
    </form>
  );
}

export default function ProfileEdit() {
  const profile = useFetch('/students/me');
  const departments = useFetch('/lookups/departments');
  const years = useFetch('/lookups/academic-years');
  const skills = useFetch('/lookups/skills');
  const [ready, setReady] = useState(false);
  useEffect(() => { setReady(!!(profile.data && departments.data && years.data)); }, [profile.data, departments.data, years.data]);
  const state = {
    data: ready ? profile.data : null,
    loading: profile.loading || departments.loading || years.loading,
    error: profile.error || departments.error || years.error,
    reload: () => { profile.reload(); departments.reload(); years.reload(); },
  };
  return (
    <>
      <PageHeader title="Edit Profile" subtitle="Keep your details accurate - eligibility checks use them" />
      <datalist id="skill-suggestions">{(skills.data || []).map((s) => <option key={s.id} value={s.name} />)}</datalist>
      <Async state={state}>
        {() => <Form profile={profile.data} departments={departments.data.filter((d) => d.active)} years={years.data} />}
      </Async>
    </>
  );
}
