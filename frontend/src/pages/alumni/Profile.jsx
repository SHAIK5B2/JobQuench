import { useEffect, useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, Card, PageHeader, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

export default function AlumniProfile() {
  const toast = useToast();
  const state = useFetch('/alumni/me');
  const departments = useFetch('/lookups/departments');
  const [form, setForm] = useState(null);
  const [skill, setSkill] = useState('');
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const a = state.data;
    if (a) setForm({
      fullName: a.fullName || '', graduationYear: a.graduationYear ?? '', departmentId: a.departmentId ?? '', currentCompany: a.currentCompany || '', currentJobRole: a.currentJobRole || '',
      industry: a.industry || '', experienceYears: a.experienceYears ?? '', careerJourney: a.careerJourney || '', interviewTips: a.interviewTips || '', linkedinUrl: a.linkedinUrl || '',
      openToMentorship: a.openToMentorship, skills: a.skills || [],
    });
  }, [state.data]);
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));
  const addSkill = () => {
    const s = skill.trim();
    if (s && !form.skills.some((x) => x.toLowerCase() === s.toLowerCase())) set('skills')([...form.skills, s]);
    setSkill('');
  };

  const save = async (e) => {
    e.preventDefault();
    const er = {};
    const yr = Number(form.graduationYear);
    if (!form.fullName.trim()) er.fullName = 'Name is required';
    if (form.graduationYear !== '' && (yr < 1980 || yr > 2100)) er.graduationYear = 'Enter a year between 1980 and 2100';
    if (form.experienceYears !== '' && (Number(form.experienceYears) < 0 || Number(form.experienceYears) > 60)) er.experienceYears = 'Enter 0 to 60';
    if (form.linkedinUrl && !/^https?:\/\/\S+$/.test(form.linkedinUrl)) er.linkedinUrl = 'Must start with http:// or https://';
    setErrors(er);
    if (Object.keys(er).length) return;
    const n = (v) => (v === '' ? null : Number(v));
    const s = (v) => (v.trim() ? v.trim() : null);
    setBusy(true);
    try {
      await api.put('/alumni/me', {
        fullName: form.fullName.trim(), graduationYear: n(form.graduationYear), departmentId: n(form.departmentId), currentCompany: s(form.currentCompany), currentJobRole: s(form.currentJobRole),
        industry: s(form.industry), experienceYears: n(form.experienceYears), careerJourney: s(form.careerJourney), interviewTips: s(form.interviewTips), linkedinUrl: s(form.linkedinUrl),
        openToMentorship: form.openToMentorship, skills: form.skills,
      });
      toast.success('Profile saved'); state.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="My Alumni Profile" subtitle="Visible to students in the alumni directory." />
      <Async state={state}>
        {() => form && (
          <form onSubmit={save}>
            <div className="row g-4">
              <div className="col-lg-7">
                <Card title="About you">
                  <TextField label="Full name" required value={form.fullName} error={errors.fullName} onChange={set('fullName')} />
                  <div className="row">
                    <TextField className="col-md-6" label="Graduation year" type="number" value={form.graduationYear} error={errors.graduationYear} onChange={set('graduationYear')} />
                    <SelectField className="col-md-6" label="Department" value={form.departmentId} placeholder="Select" options={(departments.data || []).map((d) => ({ value: d.id, label: d.name }))} onChange={set('departmentId')} />
                    <TextField className="col-md-6" label="Current company" value={form.currentCompany} onChange={set('currentCompany')} />
                    <TextField className="col-md-6" label="Current role" value={form.currentJobRole} onChange={set('currentJobRole')} />
                    <TextField className="col-md-6" label="Industry" value={form.industry} onChange={set('industry')} />
                    <TextField className="col-md-6" label="Years of experience" type="number" min="0" value={form.experienceYears} error={errors.experienceYears} onChange={set('experienceYears')} />
                  </div>
                  <TextField label="LinkedIn URL" value={form.linkedinUrl} error={errors.linkedinUrl} placeholder="https://" onChange={set('linkedinUrl')} />
                  <TextArea label="Career journey" rows={5} value={form.careerJourney} onChange={set('careerJourney')} />
                  <TextArea label="Interview tips" rows={4} value={form.interviewTips} onChange={set('interviewTips')} />
                </Card>
              </div>
              <div className="col-lg-5">
                <Card title="Mentorship" className="mb-3">
                  <div className="form-check form-switch"><input id="om" className="form-check-input" type="checkbox" role="switch" checked={form.openToMentorship} onChange={(e) => set('openToMentorship')(e.target.checked)} /><label htmlFor="om" className="form-check-label">Open to mentoring students</label></div>
                </Card>
                <Card title="Skills">
                  <div className="input-group mb-2">
                    <input className="form-control" value={skill} placeholder="Add a skill" onChange={(e) => setSkill(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); addSkill(); } }} />
                    <button type="button" className="btn btn-outline-primary" onClick={addSkill}>Add</button>
                  </div>
                  <div className="d-flex flex-wrap gap-1">
                    {form.skills.map((s) => <span key={s} className="badge text-bg-primary">{s} <button type="button" className="btn-close btn-close-white ms-1" aria-label={`Remove ${s}`} style={{ fontSize: '0.5rem' }} onClick={() => set('skills')(form.skills.filter((x) => x !== s))} /></span>)}
                  </div>
                </Card>
              </div>
            </div>
            <div className="mt-3"><SubmitButton busy={busy}>Save profile</SubmitButton></div>
          </form>
        )}
      </Async>
    </>
  );
}
