import { Link } from 'react-router-dom';
import { Async, Card, PageHeader, StatCard, StatStrip } from '../../components/ui';
import { PieChartCard, mapToSeries } from '../../components/charts';
import useFetch from '../../hooks/useFetch';
import { pretty } from '../../utils/format';

export default function AdminDashboard() {
  const state = useFetch('/admin/stats');
  return (
    <>
      <PageHeader title="System overview" subtitle="Users, placements and activity across the whole campus." />
      <Async state={state}>
        {(s) => (
          <>
            <StatStrip>
              <StatCard label="Users" value={s.totalUsers} hint={`${s.activeUsers} active`} to="/admin/users" />
              <StatCard label="Students" value={s.students} color="info" />
              <StatCard label="Companies" value={s.companies} color="warning" hint={`${s.pendingCompanies} pending`} to="/admin/companies" />
              <StatCard label="Placements" value={s.placements} color="success" />
            </StatStrip>
            <StatStrip>
              <StatCard label="Jobs" value={s.jobs} hint={`${s.openJobs} open`} />
              <StatCard label="Applications" value={s.applications} color="info" />
              <StatCard label="Drives / interviews" value={`${s.drives} / ${s.interviews}`} color="warning" />
              <StatCard label="Flagged reviews" value={s.flaggedReviews} color="danger" />
            </StatStrip>
            <div className="row g-4">
              <div className="col-lg-7"><PieChartCard title="Users by role" data={mapToSeries(s.usersByRole, pretty)} /></div>
              <div className="col-lg-5">
                <Card title="System" className="h-100">
                  <dl className="facts mb-3">
                    <div><dt>Courses available</dt><dd>{s.courses}</dd></div>
                    <div><dt>Audit log entries</dt><dd>{s.auditEntries}</dd></div>
                  </dl>
                  <ul className="queue">
                    <li><Link to="/admin/audit-logs"><span className="qi" aria-hidden="true"><i className="bi bi-journal-text" /></span>Open the audit log</Link></li>
                    <li><Link to="/admin/backups"><span className="qi" aria-hidden="true"><i className="bi bi-database" /></span>Manage backups</Link></li>
                    <li><Link to="/admin/settings"><span className="qi" aria-hidden="true"><i className="bi bi-gear" /></span>System configuration</Link></li>
                  </ul>
                </Card>
              </div>
            </div>
          </>
        )}
      </Async>
    </>
  );
}
