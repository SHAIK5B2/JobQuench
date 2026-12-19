import { Async, Card, DataTable, PageHeader, StatCard, StatStrip, StatusBadge } from '../../components/ui';
import { BarChartCard } from '../../components/charts';
import { StageLadder } from '../../components/viz';
import useFetch from '../../hooks/useFetch';
import { fmtDate, fmtLpa } from '../../utils/format';

export default function Analytics() {
  const company = useFetch('/companies/my');
  const stats = useFetch(company.data ? `/companies/${company.data.id}/stats` : null, null, { enabled: !!company.data });
  const dash = useFetch('/dashboard');
  return (
    <>
      <PageHeader title="Recruitment analytics" subtitle="How your hiring funnel is performing." />
      <Async state={company}>
        {() => (
          <Async state={stats}>
            {(s) => (
              <>
                <StatStrip>
                  <StatCard label="Jobs posted" value={s.totalJobs} hint={`${s.openJobs} open`} />
                  <StatCard label="Applications" value={s.totalApplications} color="info" />
                  <StatCard label="Shortlisted / selected" value={`${s.shortlisted} / ${s.selected}`} color="warning" />
                  <StatCard label="Hires" value={s.placements} color="success" hint={`Avg ${fmtLpa(s.averagePackage)}, top ${fmtLpa(s.highestPackage)}`} />
                </StatStrip>
                <div className="row g-4 mb-4">
                  <div className="col-lg-6">
                    <Card title="Applications by stage">
                      <Async state={dash}>{(d) => <StageLadder counts={d.recruiter?.applicationsByStatus || {}} />}</Async>
                    </Card>
                  </div>
                  <div className="col-lg-6">
                    <BarChartCard title="Applications per job" data={s.history.map((h) => ({ name: h.title, value: h.applications }))} />
                  </div>
                </div>
                <Card title="Job history">
                  <DataTable rows={s.history} rowKey="jobId" emptyTitle="No jobs yet" columns={[
                    { key: 'title', label: 'Job' }, { key: 'status', label: 'Status', render: (h) => <StatusBadge status={h.status} /> },
                    { key: 'applications', label: 'Applications' }, { key: 'placements', label: 'Hires' },
                    { key: 'createdAt', label: 'Posted', render: (h) => fmtDate(h.createdAt) },
                  ]} />
                </Card>
              </>
            )}
          </Async>
        )}
      </Async>
    </>
  );
}
