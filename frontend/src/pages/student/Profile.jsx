import { Link } from 'react-router-dom';
import { errorMessage, openFile } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import { Async, Card, Chip, EmptyState, PageHeader } from '../../components/ui';
import useFetch from '../../hooks/useFetch';
import { fmtDate, pretty } from '../../utils/format';
import { Progress } from './common';

function Row({ label, value }) {
  return (
    <div className="d-flex justify-content-between border-bottom py-2">
      <span className="text-muted">{label}</span><span className="fw-medium text-end">{value ?? '-'}</span>
    </div>
  );
}

function Link2({ href, label }) {
  return href ? <a href={href} target="_blank" rel="noreferrer noopener">{label}</a> : '-';
}

export default function Profile() {
  const state = useFetch('/students/me');
  const toast = useToast();
  const openResume = async (p) => {
    try { await openFile(`/students/${p.id}/resume/download`); } catch (e) { toast.error(errorMessage(e, 'Could not open the resume.')); }
  };
  return (
    <>
      <PageHeader title="My Profile" subtitle="How the placement cell and recruiters see you"
        actions={<Link to="/student/profile/edit" className="btn btn-primary"><i className="bi bi-pencil me-1" />Edit profile</Link>} />
      <Async state={state}>
        {(p) => (
          <div className="row g-3">
            <div className="col-lg-4">
              <Card title="Overview">
                <h2 className="h5 mb-0">{p.fullName}</h2>
                <div className="text-muted mb-3">{p.email}</div>
                <div className="mb-3">
                  <div className="d-flex justify-content-between small"><span>Profile completion</span><span>{p.profileCompletion}%</span></div>
                  <Progress value={p.profileCompletion} />
                </div>
                <div className="d-flex gap-2 flex-wrap mb-2">
                  <span className={`badge text-bg-${p.placementEligible ? 'success' : 'danger'}`}>{p.placementEligible ? 'Placement eligible' : 'Not eligible'}</span>
                  {p.placed && <span className="badge text-bg-primary">Placed</span>}
                </div>
                {p.eligibilityRemarks && <div className="small text-muted">Remarks: {p.eligibilityRemarks}</div>}
                <hr />
                <Row label="Phone" value={p.phone} />
                <Row label="LinkedIn" value={<Link2 href={p.linkedinUrl} label="Open" />} />
                <Row label="GitHub" value={<Link2 href={p.githubUrl} label="Open" />} />
                <Row label="Portfolio" value={<Link2 href={p.portfolioUrl} label="Open" />} />
                <div className="mt-3 d-flex gap-2 flex-wrap">
                  {p.resume ? <button className="btn btn-sm btn-outline-primary" onClick={() => openResume(p)}><i className="bi bi-file-earmark-pdf me-1" />View active resume</button>
                    : <Link to="/student/resumes" className="btn btn-sm btn-outline-warning">Upload a resume</Link>}
                </div>
                {p.resume?.fileAvailable === false && (
                  <div className="form-text text-danger mt-2">The file for this resume is missing on the server. <Link to="/student/resumes">Upload it again</Link>.</div>
                )}
              </Card>
            </div>
            <div className="col-lg-8">
              <Card title="Academic details" className="mb-3">
                <div className="row">
                  <div className="col-md-6">
                    <Row label="Registration number" value={p.registrationNumber} />
                    <Row label="Department" value={p.departmentName} />
                    <Row label="Degree" value={p.degree} />
                    <Row label="Academic year" value={p.academicYearLabel} />
                  </div>
                  <div className="col-md-6">
                    <Row label="Graduation year" value={p.graduationYear} />
                    <Row label="CGPA" value={p.cgpa} />
                    <Row label="Backlogs" value={p.backlogCount} />
                    <Row label="Preferred" value={[p.preferredLocation, p.preferredEmploymentType && pretty(p.preferredEmploymentType)].filter(Boolean).join(' / ') || '-'} />
                  </div>
                </div>
              </Card>
              <Card title="Skills" className="mb-3">
                {p.skills.length ? (
                  <div className="d-flex flex-wrap gap-2">
                    {p.skills.map((s) => <Chip key={s.id} skill>{s.name}{s.proficiency ? ` - ${s.proficiency}/5` : ''}</Chip>)}
                  </div>
                ) : <EmptyState icon="lightning" title="No skills added" />}
              </Card>
              <Card title="Projects" className="mb-3">
                {p.projects.length ? p.projects.map((x) => (
                  <div key={x.id} className="mb-3">
                    <div className="fw-semibold">{x.title} {x.projectUrl && <a className="small ms-2" href={x.projectUrl} target="_blank" rel="noreferrer noopener">link</a>}</div>
                    {x.techStack && <div className="small text-muted">{x.techStack}</div>}
                    {x.description && <div>{x.description}</div>}
                  </div>
                )) : <EmptyState icon="kanban" title="No projects added" />}
              </Card>
              <Card title="Certifications" className="mb-3">
                {p.certifications.length ? p.certifications.map((c) => (
                  <div key={c.id} className="mb-2">
                    <span className="fw-semibold">{c.name}</span> <span className="text-muted">{c.issuer ? `- ${c.issuer}` : ''} {c.issueDate ? `(${fmtDate(c.issueDate)})` : ''}</span>
                    {c.credentialUrl && <a className="small ms-2" href={c.credentialUrl} target="_blank" rel="noreferrer noopener">credential</a>}
                  </div>
                )) : <EmptyState icon="award" title="No certifications added" />}
              </Card>
              <Card title="Internships & experience">
                {p.experiences.length ? p.experiences.map((e) => (
                  <div key={e.id} className="mb-3">
                    <div className="fw-semibold">{e.jobRole} at {e.organization} <span className="badge text-bg-light border ms-1">{pretty(e.type)}</span></div>
                    <div className="small text-muted">{fmtDate(e.startDate)} - {e.endDate ? fmtDate(e.endDate) : 'Present'}</div>
                    {e.description && <div>{e.description}</div>}
                  </div>
                )) : <EmptyState icon="briefcase" title="No experience added" />}
              </Card>
            </div>
          </div>
        )}
      </Async>
    </>
  );
}
