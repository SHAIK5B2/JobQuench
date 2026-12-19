import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { downloadFile, errorMessage } from '../../api/client';
import { Async, Card, DataTable, PageHeader, StatusBadge } from '../../components/ui';
import { InterviewModal, StatusModal } from '../../components/workflow';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDate, fmtDateTime, fmtSize, fmtTime, pretty, ROLE_HOME } from '../../utils/format';

export default function ApplicationDetails() {
  const { id } = useParams();
  const { primaryRole } = useAuth();
  const base = ROLE_HOME[primaryRole];
  const toast = useToast();
  const state = useFetch(`/applications/${id}`);
  const [status, setStatus] = useState(false);
  const [schedule, setSchedule] = useState(false);

  return (
    <Async state={state}>
      {(d) => {
        const a = d.application;
        const s = d.student;
        const e = d.eligibility;
        return (
          <>
            <PageHeader title={a.studentName} subtitle={`Applied for ${a.jobTitle} at ${a.companyName}`} actions={(
              <>
                <Link to={`${base}/applications`} className="btn btn-outline-secondary">Back</Link>
                <button className="btn btn-primary" onClick={() => setStatus(true)}>Update status</button>
                {(a.status === 'SHORTLISTED' || a.status === 'INTERVIEW_SCHEDULED') && <button className="btn btn-success" onClick={() => setSchedule(true)}>Schedule interview</button>}
              </>
            )} />
            <div className="row g-4">
              <div className="col-lg-5">
                <Card title="Candidate" actions={<StatusBadge status={a.status} />}>
                  <dl className="row mb-0 small">
                    <dt className="col-5">Registration no.</dt><dd className="col-7">{s.registrationNumber}</dd>
                    <dt className="col-5">Email</dt><dd className="col-7">{s.email}</dd>
                    <dt className="col-5">Phone</dt><dd className="col-7">{s.phone || '-'}</dd>
                    <dt className="col-5">Department</dt><dd className="col-7">{s.departmentName}</dd>
                    <dt className="col-5">Degree</dt><dd className="col-7">{s.degree}</dd>
                    <dt className="col-5">Graduation</dt><dd className="col-7">{s.graduationYear}</dd>
                    <dt className="col-5">CGPA / backlogs</dt><dd className="col-7">{s.cgpa} / {s.backlogCount}</dd>
                    <dt className="col-5">Match</dt><dd className="col-7">{a.matchPercentage != null ? `${a.matchPercentage}%` : '-'}</dd>
                    {s.linkedinUrl && <><dt className="col-5">LinkedIn</dt><dd className="col-7"><a href={s.linkedinUrl} target="_blank" rel="noreferrer noopener">Open</a></dd></>}
                    {s.githubUrl && <><dt className="col-5">GitHub</dt><dd className="col-7"><a href={s.githubUrl} target="_blank" rel="noreferrer noopener">Open</a></dd></>}
                  </dl>
                  <div className="mt-3">{s.skills.map((k) => <span className="badge text-bg-primary me-1" key={k.id}>{k.name}</span>)}</div>
                  {a.coverNote && <div className="mt-3"><div className="small fw-semibold">Cover note</div><p className="small mb-0" style={{ whiteSpace: 'pre-wrap' }}>{a.coverNote}</p></div>}
                  {a.resumeId && (
                    <button className="btn btn-sm btn-outline-primary mt-3" onClick={() => downloadFile(`/students/${s.id}/resume/download`, { resumeId: a.resumeId }, 'resume.pdf').catch((er) => toast.error(errorMessage(er)))}>
                      <i className="bi bi-download me-1" />Download resume
                    </button>
                  )}
                </Card>
                {e && (
                  <Card title="Eligibility for this job" className="mt-3">
                    <div className="mb-2">{e.eligible ? <span className="badge text-bg-success">Eligible</span> : <span className="badge text-bg-danger">Not eligible</span>} <span className="ms-2">{e.matchPercentage}% match</span></div>
                    {e.reasons.length > 0 && <ul className="small mb-2">{e.reasons.map((r) => <li key={r}>{r}</li>)}</ul>}
                    {e.missingSkills.length > 0 && <div className="small">Missing skills: {e.missingSkills.join(', ')}</div>}
                  </Card>
                )}
              </div>
              <div className="col-lg-7">
                <Card title="Projects & experience" className="mb-3">
                  {s.projects.length === 0 && s.experiences.length === 0 && <span className="text-muted">Nothing added.</span>}
                  {s.projects.map((p) => <div key={p.id} className="mb-2"><div className="fw-semibold">{p.title}</div><div className="small text-muted">{p.techStack}</div><div className="small">{p.description}</div></div>)}
                  {s.experiences.map((x) => <div key={x.id} className="mb-2"><div className="fw-semibold">{pretty(x.type)} - {x.organization}</div><div className="small text-muted">{x.jobRole}</div></div>)}
                </Card>
                <Card title="Documents submitted" className="mb-3">
                  <DataTable rows={d.documents} emptyTitle="No documents attached" columns={[
                    { key: 'title', label: 'Title' }, { key: 'type', label: 'Type', render: (x) => pretty(x.type) },
                    { key: 'sizeBytes', label: 'Size', render: (x) => fmtSize(x.sizeBytes) },
                    { key: 'verificationStatus', label: 'Verified', render: (x) => <StatusBadge status={x.verificationStatus} /> },
                    { key: 'dl', label: '', render: (x) => <button className="btn btn-sm btn-outline-primary" onClick={() => downloadFile(`/documents/${x.id}/download`, null, x.originalName).catch((er) => toast.error(errorMessage(er)))}><i className="bi bi-download" /></button> },
                  ]} />
                </Card>
                <Card title="Interviews" className="mb-3">
                  <DataTable rows={d.interviews} emptyTitle="No interviews scheduled" columns={[
                    { key: 'roundName', label: 'Round' },
                    { key: 'interviewDate', label: 'When', render: (i) => `${fmtDate(i.interviewDate)} ${fmtTime(i.startTime)}` },
                    { key: 'status', label: 'Status', render: (i) => <StatusBadge status={i.status} /> },
                    { key: 'result', label: 'Result', render: (i) => <StatusBadge status={i.result} /> },
                  ]} />
                </Card>
                <Card title="Status history">
                  <div className="timeline">
                    {d.history.map((h) => (
                      <div className="timeline-item" key={h.id}>
                        <StatusBadge status={h.toStatus} /> <span className="small text-muted ms-2">{fmtDateTime(h.changedAt)}</span>
                        <div className="small text-muted">by {h.changedBy}{h.remarks ? ` - ${h.remarks}` : ''}</div>
                      </div>
                    ))}
                  </div>
                </Card>
              </div>
            </div>
            <StatusModal application={status ? a : null} onClose={() => setStatus(false)} onDone={state.reload} />
            <InterviewModal show={schedule} applicationId={a.id} onClose={() => setSchedule(false)} onDone={state.reload} />
          </>
        );
      }}
    </Async>
  );
}
