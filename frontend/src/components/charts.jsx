import { useState } from 'react';
import { Area, AreaChart, Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { Card, EmptyState, Segmented } from './ui';
import { PartsBar, RankBars, VIZ, useViz } from './viz';

/** Kept for older imports: the light-theme categorical palette. */
export const COLORS = VIZ.light;

function hasData(data) { return Array.isArray(data) && data.some((d) => Number(d.value) > 0); }

const tick = { fill: 'var(--viz-ink-2)', fontSize: 12 };

function Tip({ active, payload, label }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="viz-tip">
      <div className="k">{label ?? payload[0].name}</div>
      <div className="v">{payload[0].value}</div>
    </div>
  );
}

function TableView({ data }) {
  const rows = (data || []).filter((d) => d.value !== undefined && d.value !== null);
  const total = rows.reduce((s, d) => s + (Number(d.value) || 0), 0);
  return (
    <div className="table-responsive">
      <table className="table viz-table">
        <thead><tr><th scope="col">Category</th><th scope="col">Value</th><th scope="col">Share</th></tr></thead>
        <tbody>
          {rows.map((d, i) => (
            <tr key={`${d.name}-${i}`}>
              <td>{d.name}</td>
              <td>{d.value}</td>
              <td>{total ? `${Math.round(((Number(d.value) || 0) / total) * 100)}%` : '-'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Card with a chart/table switch, so every chart has a table with the same numbers. */
function VizCard({ title, data, icon, children }) {
  const [view, setView] = useState('chart');
  const has = hasData(data);
  return (
    <Card
      title={title}
      actions={has && <Segmented label={`${title} view`} value={view} onChange={setView} options={[{ value: 'chart', label: 'Chart' }, { value: 'table', label: 'Table' }]} />}
    >
      {!has ? <EmptyState icon={icon} title="No data yet" text="Figures appear here as soon as there is activity." /> : view === 'table' ? <TableView data={data} /> : children}
    </Card>
  );
}

/** data: [{ name, value }]. Long labels or many categories become ranked horizontal bars, which stay readable at any width. */
export function BarChartCard({ title, data, height = 260, horizontal }) {
  const { palette } = useViz();
  const rows = (data || []).filter((d) => d.value !== undefined);
  const longest = rows.reduce((m, d) => Math.max(m, String(d.name ?? '').length), 0);
  const ranked = horizontal || rows.length > 6 || longest > 14;
  return (
    <VizCard title={title} data={rows} icon="bar-chart">
      {ranked ? (
        <RankBars items={[...rows].sort((a, b) => (Number(b.value) || 0) - (Number(a.value) || 0))} />
      ) : (
        <ResponsiveContainer width="100%" height={height}>
          <BarChart data={rows} margin={{ top: 8, right: 4, left: -12, bottom: 0 }} barCategoryGap="32%">
            <CartesianGrid vertical={false} stroke="var(--viz-grid)" />
            <XAxis dataKey="name" interval={0} tickLine={false} axisLine={{ stroke: 'var(--viz-axis)' }} tick={tick} />
            <YAxis allowDecimals={false} tickLine={false} axisLine={false} tick={tick} />
            <Tooltip cursor={{ fill: 'var(--jq-surface-2)' }} content={<Tip />} />
            <Bar dataKey="value" fill={palette[0]} maxBarSize={24} radius={[4, 4, 0, 0]} />
          </BarChart>
        </ResponsiveContainer>
      )}
    </VizCard>
  );
}

/** Parts of a whole. Drawn as a segmented bar with a legend that carries the numbers (a donut makes close values hard to compare). */
export function PieChartCard({ title, data }) {
  const rows = (data || []).filter((d) => Number(d.value) > 0);
  return (
    <VizCard title={title} data={rows} icon="pie-chart">
      <PartsBar data={rows} label={title} />
    </VizCard>
  );
}

export function LineChartCard({ title, data, height = 260 }) {
  const { palette, theme } = useViz();
  const surface = theme === 'dark' ? '#0F2033' : '#FFFFFF';
  const c = palette[0];
  return (
    <VizCard title={title} data={data} icon="graph-up">
      <ResponsiveContainer width="100%" height={height}>
        <AreaChart data={data} margin={{ top: 10, right: 10, left: -12, bottom: 0 }}>
          <CartesianGrid vertical={false} stroke="var(--viz-grid)" />
          <XAxis dataKey="name" tickLine={false} axisLine={{ stroke: 'var(--viz-axis)' }} tick={tick} />
          <YAxis allowDecimals={false} tickLine={false} axisLine={false} tick={tick} />
          <Tooltip cursor={{ stroke: 'var(--viz-axis)' }} content={<Tip />} />
          <Area type="monotone" dataKey="value" stroke={c} strokeWidth={2} strokeLinecap="round" strokeLinejoin="round" fill={c} fillOpacity={0.1}
            dot={{ r: 4, fill: c, stroke: surface, strokeWidth: 2 }} activeDot={{ r: 5, fill: c, stroke: surface, strokeWidth: 2 }} />
        </AreaChart>
      </ResponsiveContainer>
    </VizCard>
  );
}

/** Turns {KEY: count} into [{ name: 'Key', value }] */
export function mapToSeries(obj, prettify = (s) => s) {
  return Object.entries(obj || {}).map(([k, v]) => ({ name: prettify(k), value: Number(v) }));
}
