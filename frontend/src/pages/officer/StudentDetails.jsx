import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { downloadFile, errorMessage, openFile } from '../../api/client';
import { Async, Card, DataTable, Modal, PageHeader, StatusBadge, SubmitButton, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDate, fmtDateTime, fmtSize, pretty } from '../../utils/format';

export default function OfficerStudentDetails() {
  const { id } = useParams();
  const toast = useToast();
  const profile = useFetch(`/students/${id}`);
  const resumes = useFetch(`/students/${id}/resumes`);
  const name = profile.data?.fullName;
  const docs = useFetch('/documents', { q: name, size: 50 }, { enabled: !!name });
  const apps = useFetch('/applications', { q: name, size: 50 }, { enabled: !!name });
  const [modal, setModal] = useState(false);
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(false);

  const toggle = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.put(`/students/${id}/eligibility`, { eligible: !profile.data.placementEligible, remarks: remarks.trim() || null });
      toast.success('Eligibility updated');
      setModal(false);
      profile.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const act = async (fn) => { try { await fn(); } catch (err) { toast.error(errorMessage(err, 'Download failed')); } };

  return (
    <>
      <PageHeader title="Student details" actions={<Link to="/officer/students" className="btn btn-outline-secondary"><i className="bi bi-arrow-left me-1" />Back</Link>} />
      <Async state={profile}>
        {(p) => {
          const myDocs = (docs.data?.content || []).filter((d) => d.ownerId === p.userId);
          const myApps = (apps.data?.content || []).filter((a) => a.studentId === p.id);
          return (
            <div className="row g-3">
              <div className="col-lg-4">
                <Card title={p.fullName} actions={<StatusBadge status={p.placed ? 'PLACED' : 'PENDING'} />}>
                  <dl className="row mb-0 small">
                    <dt className="col-5">Email</dt><dd className="col-7">{p.email}</dd>
                    <dt className="col-5">Phone</dt><dd className="col-7">{p.phone || '-'}</dd>
                    <dt className="col-5">Reg. No</dt><dd className="col-7">{p.registrationNumber}</dd>
                    <dt className="col-5">Department</dt><dd className="col-7">{p.departmentName}</dd>
                    <dt className="col-5">Degree</dt><dd className="col-7">{p.degree}</dd>
                    <dt className="col-5">Graduation</dt><dd className="col-7">{p.graduationYear}</dd>
                    <dt className="col-5">CGPA</dt><dd className="col-7">{p.cgpa}</dd>
                    <dt className="col-5">Backlogs</dt><dd className="col-7">{p.backlogCount}</dd>
                    <dt className="col-5">Profile</dt><dd className="col-7">{p.profileCompletion}% complete</dd>
                    <dt className="col-5">Account</dt><dd className="col-7"><StatusBadge status={p.accountStatus} /></dd>
                  </dl>
                  <hr />
                  <div className="d-flex justify-content-between align-items-center">
                    <div>
                      <div className="fw-medium">Placement eligibility</div>
                      <StatusBadge status={p.placementEligible ? 'APPROVED' : 'REJECTED'} />
                      {p.eligibilityRemarks && <div className="small text-muted mt-1">{p.eligibilityRemarks}</div>}
                    </div>
                    <button className="btn btn-sm btn-outline-primary" onClick={() => { setRemarks(''); setModal(true); }}>
                      Mark {p.placementEligible ? 'ineligible' : 'eligible'}
                    </button>
                  </div>
                  <hr />
                  <div className="small">
                    {p.linkedinUrl && <div><a href={p.linkedinUrl} target="_blank" rel="noreferrer noopener">LinkedIn</a></div>}
                    {p.githubUrl && <div><a href={p.githubUrl} target="_blank" rel="noreferrer noopener">GitHub</a></div>}
                    {p.portfolioUrl && <div><a href={p.portfolioUrl} target="_blank" rel="noreferrer noopener">Portfolio</a></div>}
                  </div>
                </Card>
              </div>
              <div className="col-lg-8">
                <Card title="Skills" className="mb-3">
                  {p.skills?.length ? p.skills.map((s) => <span key={s.id} className="badge text-bg-primary me-1 mb-1">{s.name}{s.proficiency ? ` (${s.proficiency}/5)` : ''}</span>) : <span className="text-muted">No skills added</span>}
                </Card>
                <Card title="Resumes" className="mb-3">
                  <Async state={resumes}>
                    {(list) => (
                      <DataTable rows={list} emptyTitle="No resume uploaded" columns={[
                        { key: 'originalName', label: 'File', render: (r) => <>{r.originalName}{r.fileAvailable === false && <span className="badge text-bg-danger ms-1">File missing</span>}</> },
                        { key: 'sizeBytes', label: 'Size', render: (r) => fmtSize(r.sizeBytes) },
                        { key: 'uploadedAt', label: 'Uploaded', render: (r) => fmtDateTime(r.uploadedAt) },
                        { key: 'active', label: 'Current', render: (r) => (r.active ? <span className="badge text-bg-success">Active</span> : '') },
                        { key: 'a', label: '', render: (r) => (
                          <div className="btn-group btn-group-sm">
                            <button className="btn btn-outline-primary" onClick={() => act(() => openFile(`/students/${id}/resume/download`, { resumeId: r.id }))}>View</button>
                            <button className="btn btn-outline-secondary" onClick={() => act(() => downloadFile(`/students/${id}/resume/download`, { resumeId: r.id }, r.originalName))}>Download</button>
                          </div>
                        ) },
                      ]} />
                    )}
                  </Async>
                </Card>
                <Card title="Projects, certifications & experience" className="mb-3">
                  {(p.projects?.length || p.certifications?.length || p.experiences?.length) ? (
                    <ul className="mb-0">
                      {p.projects.map((x) => <li key={`p${x.id}`}><strong>Project:</strong> {x.title}{x.techStack ? ` (${x.techStack})` : ''}</li>)}
                      {p.certifications.map((x) => <li key={`c${x.id}`}><strong>Certification:</strong> {x.name}{x.issuer ? ` - ${x.issuer}` : ''}</li>)}
                      {p.experiences.map((x) => <li key={`e${x.id}`}><strong>{pretty(x.type)}:</strong> {x.jobRole} at {x.organization}</li>)}
                    </ul>
                  ) : <span className="text-muted">Nothing added yet</span>}
                </Card>
                <Card title="Documents" className="mb-3">
                  <Async state={docs}>
                    {() => (
                      <DataTable rows={myDocs} emptyTitle="No documents uploaded" columns={[
                        { key: 'title', label: 'Title', render: (d) => d.title || d.originalName },
                        { key: 'type', label: 'Type', render: (d) => pretty(d.type) },
                        { key: 'verificationStatus', label: 'Status', render: (d) => <StatusBadge status={d.verificationStatus} /> },
                        { key: 'a', label: '', render: (d) => <button className="btn btn-sm btn-outline-primary" onClick={() => act(() => openFile(`/documents/${d.id}/download`))}>View</button> },
                      ]} />
                    )}
                  </Async>
                </Card>
                <Card title="Applications">
                  <Async state={apps}>
                    {() => (
                      <DataTable rows={myApps} emptyTitle="No applications" columns={[
                        { key: 'jobTitle', label: 'Job', render: (a) => <Link to={`/officer/applications/${a.id}`}>{a.jobTitle}</Link> },
                        { key: 'companyName', label: 'Company' },
                        { key: 'matchPercentage', label: 'Match', render: (a) => `${a.matchPercentage ?? 0}%` },
                        { key: 'status', label: 'Status', render: (a) => <StatusBadge status={a.status} /> },
                        { key: 'appliedAt', label: 'Applied', render: (a) => fmtDate(a.appliedAt) },
                      ]} />
                    )}
                  </Async>
                </Card>
              </div>
              <Modal show={modal} title="Change placement eligibility" onClose={() => setModal(false)}>
                <form onSubmit={toggle}>
                  <p>Mark <strong>{p.fullName}</strong> as <strong>{p.placementEligible ? 'INELIGIBLE' : 'ELIGIBLE'}</strong>?</p>
                  <TextArea label="Remarks" rows={2} maxLength={500} value={remarks} onChange={setRemarks} />
                  <div className="text-end"><SubmitButton busy={busy}>Confirm</SubmitButton></div>
                </form>
              </Modal>
            </div>
          );
        }}
      </Async>
    </>
  );
}
