import { Link } from 'react-router-dom';
import { Async, Card, PageHeader, StatCard, StatStrip } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import useFetch from '../../hooks/useFetch';
import { firstName } from '../../utils/format';

function Step({ to, icon, title, text }) {
  return (
    <li>
      <Link to={to}>
        <span className="qi" aria-hidden="true"><i className={`bi bi-${icon}`} /></span>
        <span className="min-w-0">
          <strong className="d-block">{title}</strong>
          <span className="text-muted small">{text}</span>
        </span>
        <i className="bi bi-chevron-right ms-auto text-muted" aria-hidden="true" />
      </Link>
    </li>
  );
}

export default function AlumniDashboard() {
  const { user } = useAuth();
  const state = useFetch('/dashboard');
  return (
    <>
      <PageHeader title={`Welcome, ${firstName(user?.fullName)}`} subtitle="Help current students with advice and openings." />
      <Async state={state}>
        {(d) => {
          const a = d.alumni || {};
          return (
            <>
              {d.announcement && <div className="band"><i className="bi bi-megaphone" aria-hidden="true" /><span>{d.announcement}</span></div>}
              <StatStrip>
                <StatCard label="Pending mentorship requests" value={a.pendingMentorshipRequests ?? 0} color="warning" to="/alumni/mentorship" />
                <StatCard label="Accepted mentees" value={a.acceptedMentees ?? 0} color="success" to="/alumni/mentorship" />
                <StatCard label="Opportunities posted" value={a.opportunitiesPosted ?? 0} to="/alumni/opportunities" />
              </StatStrip>

              <Card title="Ways to help">
                <ul className="queue">
                  <Step to="/alumni/mentorship" icon="person-raised-hand" title="Respond to mentorship requests"
                    text="Students ask for guidance on careers, interviews and skills." />
                  <Step to="/alumni/opportunities" icon="megaphone" title="Share a job opportunity"
                    text="Post openings at your company for students to apply to." />
                  <Step to="/alumni/profile" icon="person-vcard" title="Keep your profile up to date"
                    text="Students find alumni by company, role and expertise." />
                </ul>
              </Card>
            </>
          );
        }}
      </Async>
    </>
  );
}
