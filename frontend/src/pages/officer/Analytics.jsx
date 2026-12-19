import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { Async, Card, PageHeader, StatCard, StatStrip } from '../../components/ui';
import useFetch from '../../hooks/useFetch';

const money = (v) => (v == null ? '-' : Number(v).toLocaleString('en-IN', { maximumFractionDigits: 2 }));

function Chart({ data, dataKey, nameKey = 'name', color = '#00788A', height = 280 }) {
  if (!data?.length) return <p className="text-muted mb-0">No data yet.</p>;
  return (
    <div style={{ width: '100%', height }}>
      <ResponsiveContainer>
        <BarChart data={data} margin={{ top: 8, right: 8, left: -12, bottom: 8 }}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} />
          <XAxis dataKey={nameKey} tick={{ fontSize: 12 }} interval={0} angle={-15} textAnchor="end" height={60} />
          <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
          <Tooltip />
          <Bar dataKey={dataKey} fill={color} radius={[4, 4, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export default function Analytics() {
  const state = useFetch('/insights/analytics');
  return (
    <>
      <PageHeader title="Placement analytics" subtitle="Live summary of placement outcomes by department, company and year." />
      <Async state={state}>
        {(a) => (
          <>
            <StatStrip>
              <StatCard label="Placement rate" value={`${a.placementRatePercent}%`} hint={`${a.placedStudents} of ${a.totalStudents} students`} />
              <StatCard label="Offers" value={a.offers} color="success" />
              <StatCard label="Average package" value={money(a.averagePackage)} color="info" />
              <StatCard label="Highest package" value={money(a.highestPackage)} color="warning" />
            </StatStrip>
            <div className="row g-3 mt-1">
              <div className="col-lg-6"><Card title="Placed students by department"><Chart data={a.departments} dataKey="placed" /></Card></div>
              <div className="col-lg-6"><Card title="Placement rate by department (%)"><Chart data={a.departments} dataKey="ratePercent" color="#D6507A" /></Card></div>
              <div className="col-lg-6"><Card title="Top recruiting companies"><Chart data={a.topCompanies} dataKey="count" color="#7F5FD0" /></Card></div>
              <div className="col-lg-6"><Card title="Placements by offer year"><Chart data={a.placedByYear} dataKey="count" color="#F0A02A" /></Card></div>
            </div>
          </>
        )}
      </Async>
    </>
  );
}
