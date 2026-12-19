import { Link } from 'react-router-dom';
import { Async, Card, EmptyState, PageHeader, StatCard, StatStrip } from '../../components/ui';
import { StageLadder } from '../../components/viz';
import { useAuth } from '../../context/AuthContext';
import useFetch from '../../hooks/useFetch';
import { firstName } from '../../utils/format';
import { JobRow, Progress } from './common';

export default function Dashboard() {
  const { user } = useAuth();
  const state = useFetch('/dashboard');
  return (
    <>
      <PageHeader title={`Welcome back, ${firstName(user?.fullName)}`} subtitle="Where your placement stands today." />
      <Async state={state}>
        {(d) => {
          const s = d.student;
          if (!s) return <EmptyState title="No student profile found" text="This account does not have a student profile." />;
          const jobs = s.recommendedJobs || [];
          return (
            <>
              {d.announcement && <div className="band"><i className="bi bi-megaphone" aria-hidden="true" /><span>{d.announcement}</span></div>}
              {s.placed && (
                <div className="band is-good"><i className="bi bi-trophy" aria-hidden="true" /><span>Congratulations, you have a placement. See <Link to="/student/placement">Placement status</Link>.</span></div>
              )}
              {!s.placementEligible && (
                <div className="band is-wait"><i className="bi bi-exclamation-triangle" aria-hidden="true" /><span>The placement office has marked your profile as not eligible for placements. Contact the placement cell for details.</span></div>
              )}

              <StatStrip>
                <StatCard label="Applications" value={s.totalApplications} to="/student/applications" />
                <StatCard label="Upcoming drives" value={s.upcomingDrives} color="info" to="/student/drives" />
                <StatCard label="Courses in progress" value={s.coursesInProgress} color="purple" hint={`${s.coursesCompleted} completed`} to="/student/courses" />
                <StatCard label="Unread notifications" value={d.unreadNotifications} color="warning" to="/student/notifications" />
              </StatStrip>

              <div className="row g-4">
                <div className="col-lg-8">
                  <Card title="Your applications" actions={<Link to="/student/applications" className="small link-strong">View all</Link>}>
                    {s.totalApplications > 0
                      ? <StageLadder counts={s.applicationsByStatus || {}} />
                      : <EmptyState icon="send" title="You have not applied yet" text="Applications you submit appear here, stage by stage." action={<Link to="/student/jobs" className="btn btn-primary">Find jobs</Link>} />}
                  </Card>
                </div>
                <div className="col-lg-4">
                  <Card title="Profile completion" className="h-100">
                    <div className="big-figure mb-3">{s.profileCompletion}%</div>
                    <Progress value={s.profileCompletion} color={s.profileCompletion >= 80 ? 'success' : undefined} />
                    <p className="text-muted small mt-3 mb-3">A complete profile improves your job matching.</p>
                    <Link to="/student/profile/edit" className="btn btn-sm btn-outline-primary">Update profile</Link>
                    {s.pendingMentorshipRequests > 0 && (
                      <p className="small mt-3 mb-0"><Link to="/student/mentorship">{s.pendingMentorshipRequests} mentorship request{s.pendingMentorshipRequests === 1 ? '' : 's'}</Link> awaiting a reply.</p>
                    )}
                  </Card>
                </div>
              </div>

              <div className="section-head">
                <h2>Recommended for you</h2>
                <Link className="more" to="/student/jobs">Browse all jobs</Link>
              </div>
              {jobs.length ? (
                <div className="job-list">{jobs.slice(0, 5).map((j) => <JobRow key={j.id} job={j} />)}</div>
              ) : (
                <EmptyState icon="briefcase" title="No recommendations yet" text="Add skills and complete your profile to receive matching jobs."
                  action={<Link to="/student/jobs" className="btn btn-primary">Browse all jobs</Link>} />
              )}
            </>
          );
        }}
      </Async>
    </>
  );
}
