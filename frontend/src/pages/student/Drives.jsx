import { useState } from 'react';
import api, { errorMessage } from '../../api/client';
import { Async, Card, ConfirmModal, EmptyState, ErrorState, Loader, PageHeader, Pagination, SearchInput, StatusBadge } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate, fmtDateTime, fmtTime, pretty } from '../../utils/format';
import { Tabs } from './common';

export default function Drives() {
  const toast = useToast();
  const [q, setQ] = useState('');
  const [tab, setTab] = useState('upcoming');
  const list = usePagedList('/drives', { q, upcomingOnly: tab === 'upcoming' }, { size: 6, sort: 'driveDate,asc' });
  const [confirm, setConfirm] = useState(null);
  const [busy, setBusy] = useState(false);

  const toggle = async () => {
    setBusy(true);
    try {
      if (confirm.registered) await api.delete(`/drives/${confirm.id}/register`);
      else await api.post(`/drives/${confirm.id}/register`);
      toast.success(confirm.registered ? 'Registration cancelled' : 'Registered for the drive');
      setConfirm(null);
      list.reload();
    } catch (e) { toast.error(errorMessage(e)); setConfirm(null); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Placement Drives" subtitle="Campus drives, tests and training sessions." />
      <div className="d-flex flex-wrap justify-content-between gap-2">
        <Tabs value={tab} onChange={setTab} tabs={[{ value: 'upcoming', label: 'Upcoming' }, { value: 'all', label: 'All drives' }]} />
        <SearchInput value={q} onChange={setQ} placeholder="Search drives" />
      </div>
      {list.loading && !list.data ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : (
        list.data.content.length === 0 ? <EmptyState icon="calendar-x" title="No drives found" /> : (
          <>
            <div className="row g-3">
              {list.data.content.map((d) => (
                <div className="col-md-6" key={d.id}>
                  <div className="card border-0 shadow-sm h-100"><div className="card-body">
                    <div className="d-flex justify-content-between"><h2 className="h6">{d.name}</h2><span className="badge text-bg-light border">{pretty(d.driveType)}</span></div>
                    <div className="text-muted small mb-2">{d.companyName || 'Placement cell'}{d.jobRole ? ` - ${d.jobRole}` : ''}</div>
                    <div className="small mb-1"><i className="bi bi-calendar-event me-1" />{fmtDate(d.driveDate)}, {fmtTime(d.startTime)}-{fmtTime(d.endTime)}</div>
                    {d.venue && <div className="small mb-1"><i className="bi bi-geo-alt me-1" />{d.venue}</div>}
                    <div className="small mb-1"><i className="bi bi-hourglass me-1" />Register by {fmtDateTime(d.registrationDeadline)}</div>
                    {d.eligibilityNotes && <div className="small text-muted">{d.eligibilityNotes}</div>}
                    {d.eligible === false && <div className="alert alert-warning py-1 px-2 small mt-2 mb-0">{(d.eligibilityReasons || []).join('; ') || 'You are not eligible for this drive.'}</div>}
                    <div className="mt-3 d-flex justify-content-between align-items-center">
                      <span className="small text-muted">{d.registrationCount} registered</span>
                      {d.registered
                        ? <button className="btn btn-sm btn-outline-danger" disabled={!d.registrationOpen} onClick={() => setConfirm(d)}>Cancel registration</button>
                        : <button className="btn btn-sm btn-primary" disabled={!d.registrationOpen || d.eligible === false} onClick={() => setConfirm(d)}>{d.registrationOpen ? 'Register' : 'Registration closed'}</button>}
                    </div>
                  </div></div>
                </div>
              ))}
            </div>
            <Pagination page={list.data.page} totalPages={list.data.totalPages} totalElements={list.data.totalElements} size={list.data.size} onPage={list.setPage} />
          </>
        )
      )}
      <ConfirmModal show={!!confirm} busy={busy} danger={confirm?.registered} title={confirm?.registered ? 'Cancel registration' : 'Register for drive'}
        message={confirm ? `${confirm.registered ? 'Cancel your registration for' : 'Register for'} "${confirm.name}"?` : ''} confirmText="Yes" onConfirm={toggle} onCancel={() => setConfirm(null)} />
    </>
  );
}
