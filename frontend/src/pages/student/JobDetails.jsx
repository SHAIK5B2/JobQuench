import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Async, Card, Chip, Modal, PageHeader, StatusBadge, SubmitButton, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime, fmtLpa, pretty } from '../../utils/format';
import { MatchBadge, Progress } from './common';

function Check({ ok, label, detail }) {
  return (
    <li>
      <i className={`bi bi-${ok ? 'check-circle-fill ok' : 'x-circle-fill no'}`} aria-hidden="true" />
      <span>{label}<span className="visually-hidden">{ok ? ': met' : ': not met'}</span></span>
      <span className="detail">{detail}</span>
    </li>
  );
}

function Section({ title, children }) {
  return (
    <section className="mb-4">
      <h3 className="h6 mb-2">{title}</h3>
      {children}
    </section>
  );
}

export default function JobDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  const toast = useToast();
  const job = useFetch(`/jobs/${id}`);
  const elig = useFetch(`/jobs/${id}/eligibility`);
  const me = useFetch('/students/me');
  const resumes = useFetch(me.data ? `/students/${me.data.id}/resumes` : null, null, { enabled: !!me.data });
  const [show, setShow] = useState(false);
  const [cover, setCover] = useState('');
  const [resumeId, setResumeId] = useState('');
  const [busy, setBusy] = useState(false);

  const apply = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.post('/applications', { jobId: Number(id), resumeId: resumeId ? Number(resumeId) : null, coverNote: cover.trim() || null });
      toast.success('Application submitted');
      setShow(false);
      job.reload();
      navigate('/student/applications');
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <Async state={job}>
      {(j) => {
        const e = elig.data;
        const expired = j.applicationDeadline && new Date(j.applicationDeadline) < new Date();
        const canApply = j.status === 'OPEN' && !expired && !j.applied && e?.eligible;
        return (
          <>
            <PageHeader title={j.title} subtitle={`${j.companyName}${j.location ? `, ${j.location}` : ''}`} actions={(
              <>
                <Link to="/student/jobs" className="btn btn-outline-secondary">Back to jobs</Link>
                {j.applied
                  ? (
                    <>
                      <StatusBadge status={j.applicationStatus} />
                      <Link to="/student/applications" className="btn btn-primary">View application</Link>
                    </>
                  )
                  : <button className="btn btn-primary" disabled={!canApply} onClick={() => setShow(true)}>Apply now</button>}
              </>
            )} />
            <div className="row g-4">
              <div className="col-lg-8">
                <Card title="About the role">
                  <div className="chip-row mb-4">
                    <StatusBadge status={j.status} />
                    <Chip>{pretty(j.employmentType)}</Chip>
                    <Chip icon="cash-stack">{fmtLpa(j.salaryPackage)}</Chip>
                    {j.vacancies != null && <Chip icon="people">{j.vacancies} vacancies</Chip>}
                    <Chip icon="calendar-event">Deadline {fmtDateTime(j.applicationDeadline)}</Chip>
                  </div>
                  <Section title="Description"><p style={{ whiteSpace: 'pre-wrap' }} className="mb-0">{j.description}</p></Section>
                  {j.responsibilities && <Section title="Responsibilities"><p style={{ whiteSpace: 'pre-wrap' }} className="mb-0">{j.responsibilities}</p></Section>}
                  {j.requiredQualification && <Section title="Qualification"><p className="mb-0">{j.requiredQualification}</p></Section>}
                  {j.interviewProcess && <Section title="Interview process"><p style={{ whiteSpace: 'pre-wrap' }} className="mb-0">{j.interviewProcess}</p></Section>}
                  <Section title="Required skills">
                    <div className="chip-row">
                      {j.requiredSkills.length ? j.requiredSkills.map((s) => <Chip skill key={s}>{s}</Chip>) : <span className="text-muted">None specified</span>}
                    </div>
                  </Section>
                </Card>
              </div>
              <div className="col-lg-4">
                <Card title="Your eligibility" actions={e && <MatchBadge match={{ eligible: e.eligible, matchPercentage: e.matchPercentage }} />}>
                  <Async state={elig}>
                    {(r) => (
                      <>
                        <div className="d-flex justify-content-between small text-muted mb-2"><span>Skill and profile match</span><b className="text-body">{r.matchPercentage}%</b></div>
                        <Progress value={r.matchPercentage} color={r.eligible ? undefined : 'secondary'} />
                        <ul className="checks mt-3">
                          <Check ok={r.cgpaOk} label="CGPA" detail={`${r.studentCgpa ?? '-'} / min ${r.requiredCgpa ?? 'none'}`} />
                          <Check ok={r.departmentOk} label="Department" detail={r.studentDepartment || '-'} />
                          <Check ok={r.graduationYearOk} label="Graduation year" detail={`${r.studentGraduationYear ?? '-'} / ${r.requiredGraduationYear ?? 'any'}`} />
                          <Check ok={r.backlogOk} label="Backlogs" detail={`${r.studentBacklogs ?? 0} / max ${r.maxBacklogs ?? 'any'}`} />
                        </ul>
                        {r.reasons.length > 0 && <div className="alert alert-warning mt-3 mb-0 small"><ul className="mb-0 ps-3">{r.reasons.map((x) => <li key={x}>{x}</li>)}</ul></div>}
                        {r.missingSkills.length > 0 && (
                          <div className="mt-3">
                            <div className="small fw-semibold mb-2">Skills to build</div>
                            <div className="chip-row">{r.missingSkills.map((s) => <Chip icon="plus-lg" key={s}>{s}</Chip>)}</div>
                            <div className="mt-2"><Link to="/student/courses" className="small">Find courses</Link></div>
                          </div>
                        )}
                      </>
                    )}
                  </Async>
                </Card>
              </div>
            </div>
            <Modal show={show} title={`Apply to ${j.title}`} onClose={() => setShow(false)}>
              <form onSubmit={apply}>
                <div className="mb-3">
                  <label className="form-label" htmlFor="apply-resume">Resume</label>
                  <select id="apply-resume" className="form-select" value={resumeId} onChange={(ev) => setResumeId(ev.target.value)}>
                    <option value="">Use my active resume</option>
                    {(resumes.data || []).map((r) => <option key={r.id} value={r.id}>{r.originalName}{r.active ? ' (active)' : ''}</option>)}
                  </select>
                  {resumes.data && resumes.data.length === 0 && <div className="form-text text-danger">You have not uploaded a resume yet. <Link to="/student/resumes">Upload one</Link>.</div>}
                </div>
                <TextArea label="Cover note (optional)" value={cover} maxLength={2000} onChange={setCover} />
                <div className="text-end"><SubmitButton busy={busy}>Submit application</SubmitButton></div>
              </form>
            </Modal>
          </>
        );
      }}
    </Async>
  );
}
