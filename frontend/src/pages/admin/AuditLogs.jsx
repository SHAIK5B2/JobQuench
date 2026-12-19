import { useState } from 'react';
import { PagedTable, PageHeader, SearchInput, TextField } from '../../components/ui';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime } from '../../utils/format';

export default function AuditLogs() {
  const [f, setF] = useState({ action: '', user: '', entityType: '', from: '', to: '' });
  const bad = f.from && f.to && f.to < f.from;
  const list = usePagedList('/admin/audit-logs', bad ? { ...f, to: '' } : f, { size: 20 });
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));
  return (
    <>
      <PageHeader title="Audit Logs" subtitle="Security-relevant actions recorded by the system." />
      <div className="row g-2 mb-3 align-items-end">
        <div className="col-md-3"><SearchInput value={f.action} onChange={set('action')} placeholder="Action (e.g. LOGIN)" /></div>
        <div className="col-md-3"><SearchInput value={f.user} onChange={set('user')} placeholder="User e-mail" /></div>
        <div className="col-md-2"><SearchInput value={f.entityType} onChange={set('entityType')} placeholder="Entity type" /></div>
        <TextField className="col-md-2 mb-0" label="From" type="date" value={f.from} onChange={set('from')} />
        <TextField className="col-md-2 mb-0" label="To" type="date" value={f.to} error={bad ? 'Before start' : null} onChange={set('to')} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No audit entries" columns={[
          { key: 'createdAt', label: 'When', render: (a) => fmtDateTime(a.createdAt) }, { key: 'userEmail', label: 'User', render: (a) => a.userEmail || 'system' },
          { key: 'action', label: 'Action', render: (a) => <code>{a.action}</code> }, { key: 'entityType', label: 'Entity', render: (a) => (a.entityType ? `${a.entityType}${a.entityId ? ` #${a.entityId}` : ''}` : '-') },
          { key: 'details', label: 'Details' }, { key: 'ipAddress', label: 'IP' },
        ]} />
      </div></div>
    </>
  );
}
