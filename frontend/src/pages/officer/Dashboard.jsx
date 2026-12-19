import { Link } from 'react-router-dom';
import { Async, Card, PageHeader, StatCard, StatStrip } from '../../components/ui';
import { BarChartCard, PieChartCard } from '../../components/charts';
import useFetch from '../../hooks/useFetch';
import { useAuth } from '../../context/AuthContext';
import { firstName } from '../../utils/format';

function QueueItem({ to, icon, label, count }) {
  const n = Number(count) || 0;
  return (
    <li>
      <Link to={to}>
        <span className="qi" aria-hidden="true"><i className={`bi bi-${icon}`} /></span>
        <span>{label}</span>
        <span className={`qn${n > 0 ? ' is-hot' : ''}`}>{n}</span>
      </Link>
    </li>
  );
}

export default function OfficerDashboard() {
  const { user } = useAuth();
  const state = useFetch('/dashboard');
  return (
    <>
      <PageHeader title={`Welcome, ${firstName(user?.fullName)}`} subtitle="Placement office overview. Every figure comes straight from the database." />
      <Async state={state}>
        {(d) => {
          const o = d.officer || {};
          const depts = o.departmentStats || [];
          return (
            <>
              {d.announcement && <div className="band"><i className="bi bi-megaphone" aria-hidden="true" /><span>{d.announcement}</span></div>}
              <StatStrip>
                <StatCard label="Total students" value={o.totalStudents} to="/officer/students" />
                <StatCard label="Placed students" value={o.placedStudents} color="success" hint={`${o.placementPercentage ?? 0}% placement`} to="/officer/placements" />
                <StatCard label="Unplaced students" value={o.unplacedStudents} color="warning" to="/officer/students" />
                <StatCard label="Open jobs" value={o.openJobs} color="info" to="/officer/jobs" />
              </StatStrip>

              <div className="row g-4 mb-4">
                <div className="col-lg-7">
                  <Card title="Needs your attention">
                    <ul className="queue">
                      <QueueItem to="/officer/jobs" icon="briefcase" label="Jobs awaiting approval" count={o.pendingJobApprovals} />
                      <QueueItem to="/officer/companies" icon="building-exclamation" label="Companies awaiting verification" count={o.pendingCompanyApprovals} />
                      <QueueItem to="/officer/documents" icon="file-earmark-check" label="Documents to verify" count={o.pendingDocuments} />
                      <QueueItem to="/officer/reviews" icon="flag" label="Reviews flagged for moderation" count={o.flaggedReviews} />
                    </ul>
                  </Card>
                </div>
                <div className="col-lg-5">
                  <PieChartCard title="Placed and unplaced" data={[{ name: 'Placed', value: o.placedStudents || 0 }, { name: 'Unplaced', value: o.unplacedStudents || 0 }]} />
                </div>
              </div>

              <div className="row g-4">
                <div className="col-lg-8">
                  <BarChartCard title="Placed students by department" data={depts.map((r) => ({ name: r[0], value: Number(r[2]) }))} />
                </div>
                <div className="col-lg-4">
                  <Card title="Coming up" className="h-100">
                    <ul className="queue">
                      <QueueItem to="/officer/drives" icon="calendar-event" label="Upcoming drives" count={o.upcomingDrives} />
                      <QueueItem to="/officer/interviews" icon="camera-video" label="Upcoming interviews" count={o.upcomingInterviews} />
                    </ul>
                  </Card>
                </div>
              </div>
            </>
          );
        }}
      </Async>
    </>
  );
}
