import { useEffect, useState } from 'react';
import api, { downloadFile, errorMessage } from '../../api/client';
import { Card, ErrorState, Loader, PageHeader, SelectField, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { pretty } from '../../utils/format';

const label = (k) => pretty(k.replace(/([A-Z])/g, '_$1'));

export default function Reports() {
  const toast = useToast();
  const keys = useFetch('/reports');
  const departments = useFetch('/lookups/departments');
  const years = useFetch('/lookups/academic-years');
  const companies = useFetch('/lookups/companies');
  const [key, setKey] = useState('overview');
  const [f, setF] = useState({ departmentId: '', academicYearId: '', graduationYear: '', companyId: '', from: '', to: '' });
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const params = Object.fromEntries(Object.entries(f).filter(([, v]) => v !== ''));
  const dateErr = f.from && f.to && f.to < f.from ? 'End date must not be before start date' : null;

  const generate = async () => {
    if (dateErr) { toast.error(dateErr); return; }
    setLoading(true); setError(null);
    try { const { data } = await api.get(`/reports/${key}`, { params }); setReport(data); } catch (e) { setError(errorMessage(e)); setReport(null); } finally { setLoading(false); }
  };
  useEffect(() => { generate(); /* eslint-disable-next-line */ }, [key]);

  const exportAs = (format) => downloadFile(`/reports/${key}/export`, { ...params, format }, `${key}-report.${format}`).catch((e) => toast.error(errorMessage(e)));
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  return (
    <>
      <PageHeader title="Reports" subtitle="Computed live from placement data. Export to CSV, Excel or PDF."
        actions={<div className="btn-group"><button className="btn btn-outline-primary" onClick={() => exportAs('csv')}>CSV</button><button className="btn btn-outline-primary" onClick={() => exportAs('xlsx')}>Excel</button><button className="btn btn-outline-primary" onClick={() => exportAs('pdf')}>PDF</button></div>} />
      <Card className="mb-3">
        <div className="row g-2 align-items-end">
          <SelectField className="col-md-3 mb-0" label="Report" value={key} options={(keys.data || ['overview']).map((k) => ({ value: k, label: label(k) }))} onChange={setKey} />
          <SelectField className="col-md-3 mb-0" label="Department" value={f.departmentId} placeholder="All" options={(departments.data || []).map((d) => ({ value: d.id, label: d.name }))} onChange={set('departmentId')} />
          <SelectField className="col-md-3 mb-0" label="Academic year" value={f.academicYearId} placeholder="All" options={(years.data || []).map((y) => ({ value: y.id, label: y.name || y.label }))} onChange={set('academicYearId')} />
          <SelectField className="col-md-3 mb-0" label="Company" value={f.companyId} placeholder="All" options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={set('companyId')} />
          <TextField className="col-md-2 mb-0" label="Grad. year" type="number" value={f.graduationYear} onChange={set('graduationYear')} />
          <TextField className="col-md-3 mb-0" label="From" type="date" value={f.from} onChange={set('from')} />
          <TextField className="col-md-3 mb-0" label="To" type="date" value={f.to} error={dateErr} onChange={set('to')} />
          <div className="col-md-2"><button className="btn btn-primary w-100" onClick={generate} disabled={loading}>Apply</button></div>
        </div>
      </Card>
      {loading && <Loader />}
      {error && <ErrorState message={error} onRetry={generate} />}
      {report && !loading && (
        <>
          {Object.keys(report.summary || {}).length > 0 && (
            <div className="row g-3 mb-3">
              {Object.entries(report.summary).map(([k, v]) => (
                <div className="col-6 col-md-3" key={k}><div className="card border-0 shadow-sm"><div className="card-body"><div className="small text-muted">{label(k)}</div><div className="fs-4 fw-bold">{String(v)}</div></div></div></div>
              ))}
            </div>
          )}
          <Card title={report.title}>
            {report.rows.length === 0 ? <p className="text-muted mb-0">No data for the selected filters.</p> : (
              <div className="table-responsive">
                <table className="table table-sm table-hover align-middle mb-0">
                  <thead><tr>{report.columns.map((c) => <th key={c}>{c}</th>)}</tr></thead>
                  <tbody>{report.rows.map((r, i) => <tr key={i}>{r.map((c, j) => <td key={j}>{c === null || c === undefined ? '-' : String(c)}</td>)}</tr>)}</tbody>
                </table>
              </div>
            )}
          </Card>
        </>
      )}
    </>
  );
}
