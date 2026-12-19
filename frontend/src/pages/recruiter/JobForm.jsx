import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Card, Loader, PageHeader, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { toLocalInput } from '../../utils/format';
import { EMPLOYMENT_TYPES } from '../../utils/transitions';

const EMPTY = {
  title: '', description: '', responsibilities: '', requiredQualification: '', minCgpa: '', maxBacklogs: '', graduationYear: '', location: '',
  employmentType: 'FULL_TIME', salaryPackage: '', applicationDeadline: '', vacancies: 1, interviewProcess: '', requiredSkills: [], eligibleDepartmentIds: [],
};

export default function JobForm() {
  const { id } = useParams();
  const editing = !!id;
  const navigate = useNavigate();
  const toast = useToast();
  const departments = useFetch('/lookups/departments');
  const skillCatalog = useFetch('/lookups/skills');
  const existing = useFetch(editing ? `/jobs/${id}` : null, null, { enabled: editing });
  const [form, setForm] = useState(EMPTY);
  const [skillInput, setSkillInput] = useState('');
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const j = existing.data;
    if (!j) return;
    setForm({
      title: j.title, description: j.description, responsibilities: j.responsibilities || '', requiredQualification: j.requiredQualification || '',
      minCgpa: j.minCgpa ?? '', maxBacklogs: j.maxBacklogs ?? '', graduationYear: j.graduationYear ?? '', location: j.location || '', employmentType: j.employmentType,
      salaryPackage: j.salaryPackage ?? '', applicationDeadline: toLocalInput(j.applicationDeadline), vacancies: j.vacancies ?? 1, interviewProcess: j.interviewProcess || '',
      requiredSkills: j.requiredSkills, eligibleDepartmentIds: j.eligibleDepartments.map((d) => d.id),
    });
  }, [existing.data]);

  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));
  const addSkill = () => {
    const s = skillInput.trim();
    if (s && !form.requiredSkills.some((x) => x.toLowerCase() === s.toLowerCase())) set('requiredSkills')([...form.requiredSkills, s]);
    setSkillInput('');
  };
  const toggleDept = (did) => set('eligibleDepartmentIds')(form.eligibleDepartmentIds.includes(did) ? form.eligibleDepartmentIds.filter((x) => x !== did) : [...form.eligibleDepartmentIds, did]);

  const validate = () => {
    const e = {};
    if (!form.title.trim()) e.title = 'Title is required';
    if (form.description.trim().length < 20) e.description = 'Description must be at least 20 characters';
    if (!form.applicationDeadline) e.applicationDeadline = 'Deadline is required';
    else if (new Date(form.applicationDeadline) <= new Date()) e.applicationDeadline = 'Deadline must be in the future';
    if (!form.vacancies || Number(form.vacancies) < 1) e.vacancies = 'At least one vacancy';
    if (form.title.trim().length > 150) e.title = 'Title can be at most 150 characters';
    if (form.description.length > 8000) e.description = 'Description can be at most 8000 characters';
    if (Number(form.vacancies) > 10000) e.vacancies = 'Vacancies must be between 1 and 10000';
    if (form.minCgpa !== '' && (Number(form.minCgpa) < 0 || Number(form.minCgpa) > 10)) e.minCgpa = 'CGPA must be between 0 and 10';
    if (form.maxBacklogs !== '' && (Number(form.maxBacklogs) < 0 || Number(form.maxBacklogs) > 50)) e.maxBacklogs = 'Backlogs must be between 0 and 50';
    if (form.graduationYear !== '' && (Number(form.graduationYear) < 2000 || Number(form.graduationYear) > 2100)) e.graduationYear = 'Enter a 4-digit year between 2000 and 2100 (e.g. 2027)';
    if (form.salaryPackage !== '' && Number(form.salaryPackage) < 0) e.salaryPackage = 'Package cannot be negative';
    if (form.salaryPackage !== '' && Number(form.salaryPackage) > 1000) e.salaryPackage = 'Enter the package in LPA (lakhs per annum), e.g. 6.5 for ₹6,50,000. Maximum 1000';
    return e;
  };

  const submit = (submitForApproval) => async (ev) => {
    ev.preventDefault();
    const e = validate();
    setErrors(e);
    if (Object.keys(e).length) { toast.error('Please fix the highlighted fields.'); return; }
    const num = (v) => (v === '' || v === null ? null : Number(v));
    const body = {
      title: form.title.trim(), description: form.description.trim(), responsibilities: form.responsibilities.trim() || null,
      requiredQualification: form.requiredQualification.trim() || null, minCgpa: num(form.minCgpa), maxBacklogs: num(form.maxBacklogs),
      graduationYear: num(form.graduationYear), location: form.location.trim() || null, employmentType: form.employmentType,
      salaryPackage: num(form.salaryPackage), applicationDeadline: `${form.applicationDeadline}:00`.slice(0, 19), vacancies: Number(form.vacancies),
      interviewProcess: form.interviewProcess.trim() || null, requiredSkills: form.requiredSkills, eligibleDepartmentIds: form.eligibleDepartmentIds,
      submit: submitForApproval,
    };
    setBusy(true);
    try {
      if (editing) await api.put(`/jobs/${id}`, body); else await api.post('/jobs', body);
      toast.success(submitForApproval ? 'Job submitted for approval' : 'Job saved as draft');
      navigate('/recruiter/jobs');
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  if (editing && existing.loading && !existing.data) return <Loader />;
  const suggestions = (skillCatalog.data || []).map((s) => s.name);

  return (
    <>
      <PageHeader title={editing ? 'Edit Job' : 'Create Job'} subtitle="Jobs are reviewed by the placement office before students can see them." />
      <form onSubmit={submit(true)}>
        <div className="row g-4">
          <div className="col-lg-8">
            <Card title="Job details">
              <TextField label="Title" required value={form.title} error={errors.title} maxLength={150} onChange={set('title')} />
              <TextArea label="Description" required rows={5} value={form.description} error={errors.description} onChange={set('description')} />
              <TextArea label="Responsibilities" rows={3} value={form.responsibilities} onChange={set('responsibilities')} />
              <div className="row">
                <TextField className="col-md-6" label="Required qualification" value={form.requiredQualification} onChange={set('requiredQualification')} />
                <TextField className="col-md-6" label="Location" value={form.location} onChange={set('location')} />
                <SelectField className="col-md-4" label="Employment type" required value={form.employmentType} options={EMPLOYMENT_TYPES} onChange={set('employmentType')} />
                <TextField className="col-md-4" label="Package (LPA)" type="number" step="0.01" min="0" max="1000" help="In lakhs per annum, e.g. 6.5 = ₹6,50,000" value={form.salaryPackage} error={errors.salaryPackage} onChange={set('salaryPackage')} />
                <TextField className="col-md-4" label="Vacancies" type="number" min="1" required value={form.vacancies} error={errors.vacancies} onChange={set('vacancies')} />
                <TextField className="col-md-6" label="Application deadline" type="datetime-local" required value={form.applicationDeadline} error={errors.applicationDeadline} onChange={set('applicationDeadline')} />
              </div>
              <TextArea label="Interview process" rows={2} value={form.interviewProcess} onChange={set('interviewProcess')} />
            </Card>
          </div>
          <div className="col-lg-4">
            <Card title="Eligibility" className="mb-3">
              <TextField label="Minimum CGPA" type="number" step="0.01" min="0" max="10" value={form.minCgpa} error={errors.minCgpa} onChange={set('minCgpa')} />
              <TextField label="Maximum backlogs" type="number" min="0" max="50" value={form.maxBacklogs} error={errors.maxBacklogs} onChange={set('maxBacklogs')} />
              <TextField label="Graduation year" type="number" min="2000" max="2100" help="4-digit year, e.g. 2027" value={form.graduationYear} error={errors.graduationYear} onChange={set('graduationYear')} />
              <div className="mb-2 fw-medium">Eligible departments <span className="text-muted small">(none = all)</span></div>
              {(departments.data || []).map((d) => (
                <div className="form-check" key={d.id}>
                  <input className="form-check-input" type="checkbox" id={`dep${d.id}`} checked={form.eligibleDepartmentIds.includes(d.id)} onChange={() => toggleDept(d.id)} />
                  <label className="form-check-label" htmlFor={`dep${d.id}`}>{d.name}</label>
                </div>
              ))}
            </Card>
            <Card title="Required skills">
              <div className="input-group mb-2">
                <input className="form-control" list="skill-options" value={skillInput} placeholder="Add a skill" onChange={(e) => setSkillInput(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); addSkill(); } }} />
                <button type="button" className="btn btn-outline-primary" onClick={addSkill}>Add</button>
              </div>
              <datalist id="skill-options">{suggestions.map((s) => <option key={s} value={s} />)}</datalist>
              <div className="d-flex flex-wrap gap-1">
                {form.requiredSkills.map((s) => (
                  <span key={s} className="badge text-bg-primary">{s} <button type="button" className="btn-close btn-close-white btn-sm ms-1" aria-label={`Remove ${s}`} style={{ fontSize: '0.5rem' }} onClick={() => set('requiredSkills')(form.requiredSkills.filter((x) => x !== s))} /></span>
                ))}
              </div>
            </Card>
          </div>
        </div>
        <div className="d-flex gap-2 mt-4">
          <SubmitButton busy={busy}>Submit for approval</SubmitButton>
          <button type="button" className="btn btn-outline-secondary" disabled={busy} onClick={submit(false)}>Save as draft</button>
          <button type="button" className="btn btn-link" onClick={() => navigate('/recruiter/jobs')}>Cancel</button>
        </div>
      </form>
    </>
  );
}
