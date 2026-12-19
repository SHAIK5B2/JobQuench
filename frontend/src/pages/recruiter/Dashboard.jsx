import { Link } from 'react-router-dom';
import { Async, Card, PageHeader, StatCard, StatStrip, StatusBadge } from '../../components/ui';
import { PieChartCard, mapToSeries } from '../../components/charts';
import { StageLadder } from '../../components/viz';
import useFetch from '../../hooks/useFetch';
import { pretty } from '../../utils/format';

export default function RecruiterDashboard() {
  const state = useFetch('/dashboard');
  return (
    <>
      <PageHeader title="Hiring overview" subtitle="Your hiring activity on campus." actions={<Link to="/recruiter/jobs/new" className="btn btn-primary">Post a job</Link>} />
      <Async state={state}>
        {(d) => {
          const r = d.recruiter;
          if (!r?.companyId) {
            return (
              <div className="band is-wait"><i className="bi bi-exclamation-triangle" aria-hidden="true" />
                <span>Your account is not linked to a company yet. The placement office will assign you to one; you can also check your <Link to="/recruiter/company">company profile</Link>.</span>
              </div>
            );
          }
          return (
            <>
              {d.announcement && <div className="band"><i className="bi bi-megaphone" aria-hidden="true" /><span>{d.announcement}</span></div>}
              {r.companyStatus !== 'APPROVED' && (
                <div className="band is-wait"><i className="bi bi-hourglass-split" aria-hidden="true" />
                  <span>Your company <strong>{r.companyName}</strong> is <strong>{pretty(r.companyStatus)}</strong>. Jobs can be published only after the placement office approves the company.</span>
                </div>
              )}
              <StatStrip>
                <StatCard label="Open jobs" value={r.jobsByStatus?.OPEN ?? 0} to="/recruiter/jobs" />
                <StatCard label="Total applicants" value={r.totalApplications} color="info" to="/recruiter/applications" />
                <StatCard label="Upcoming interviews" value={r.upcomingInterviews} color="warning" to="/recruiter/interviews" />
                <StatCard label="Hired" value={r.hired} color="success" hint={`${r.offers} offers made`} />
              </StatStrip>
              <div className="row g-4">
                <div className="col-lg-7">
                  <Card title="Applicants by stage" actions={<Link to="/recruiter/applications" className="small link-strong">View applicants</Link>}>
                    <StageLadder counts={r.applicationsByStatus || {}} />
                  </Card>
                </div>
                <div className="col-lg-5">
                  <PieChartCard title="Jobs by status" data={mapToSeries(r.jobsByStatus, pretty)} />
                </div>
              </div>
              <Card title="Company" className="mt-4">
                <div className="d-flex justify-content-between align-items-center gap-3">
                  <Link to="/recruiter/company" className="fw-semibold">{r.companyName}</Link>
                  <StatusBadge status={r.companyStatus} />
                </div>
              </Card>
            </>
          );
        }}
      </Async>
    </>
  );
}
