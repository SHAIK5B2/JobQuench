import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Async, Card, PageHeader } from '../../components/ui';
import useFetch from '../../hooks/useFetch';
import { MentorshipModal } from './AlumniDirectory';

export default function AlumniDetails() {
  const { id } = useParams();
  const state = useFetch(`/alumni/${id}`);
  const [open, setOpen] = useState(false);
  return (
    <Async state={state}>
      {(a) => (
        <>
          <PageHeader title={a.fullName} subtitle={`${a.currentJobRole || 'Alumnus'}${a.currentCompany ? ` at ${a.currentCompany}` : ''}`} actions={(
            <>
              <Link to="/student/alumni" className="btn btn-outline-secondary">Back</Link>
              <Link to={`/student/chat?to=${a.userId}`} className="btn btn-outline-primary"><i className="bi bi-chat-dots me-1" />Chat</Link>
              <button className="btn btn-primary" disabled={!a.openToMentorship} onClick={() => setOpen(true)}>{a.openToMentorship ? 'Request mentorship' : 'Not mentoring'}</button>
            </>
          )} />
          <div className="row g-4">
            <div className="col-lg-4">
              <Card title="Details">
                <dl className="mb-0 small">
                  <dt>Department</dt><dd>{a.departmentName || '-'}</dd>
                  <dt>Graduation year</dt><dd>{a.graduationYear || '-'}</dd>
                  <dt>Industry</dt><dd>{a.industry || '-'}</dd>
                  <dt>Experience</dt><dd>{a.experienceYears != null ? `${a.experienceYears} years` : '-'}</dd>
                  {a.linkedinUrl && <><dt>LinkedIn</dt><dd><a href={a.linkedinUrl} target="_blank" rel="noreferrer noopener">Profile</a></dd></>}
                </dl>
                <div className="mt-2">{a.skills.map((s) => <span className="badge text-bg-primary me-1" key={s}>{s}</span>)}</div>
              </Card>
            </div>
            <div className="col-lg-8">
              <Card title="Career journey" className="mb-3"><p className="mb-0" style={{ whiteSpace: 'pre-wrap' }}>{a.careerJourney || 'Not shared yet.'}</p></Card>
              <Card title="Interview tips"><p className="mb-0" style={{ whiteSpace: 'pre-wrap' }}>{a.interviewTips || 'Not shared yet.'}</p></Card>
            </div>
          </div>
          {open && <MentorshipModal alumni={a} onClose={() => setOpen(false)} />}
        </>
      )}
    </Async>
  );
}
