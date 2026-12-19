import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Async, Chip, ConfirmModal, EmptyState, ErrorState, Loader, Modal, PageHeader, Pagination, StatusBadge } from '../../components/ui';
import { StageTrack } from '../../components/viz';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate, fmtDateTime } from '../../utils/format';
import { ENDED, STAGES, heatAt, stageIndex } from '../../utils/heat';

/** Colour for a point in the history: its place on the heat line, or the "bad" tone when the application ended outside it. */
const historyColor = (status) => {
  const i = stageIndex(status);
  return i >= 0 ? heatAt(i / (STAGES.length - 1)) : ENDED.includes(status) ? 'var(--tone-bad)' : 'var(--heat-quench)';
};

function History({ id }) {
  const h = useFetch(`/applications/${id}/history`);
  return (
    <Async state={h}>
      {(rows) => (
        <div className="timeline">
          {rows.map((r) => (
            <div className="timeline-item" key={r.id} style={{ '--c': historyColor(r.toStatus) }}>
              <div><StatusBadge status={r.toStatus} /><span className="when">{fmtDateTime(r.changedAt)}</span></div>
              <div className="small text-muted mt-1">by {r.changedBy}{r.remarks ? `: ${r.remarks}` : ''}</div>
            </div>
          ))}
        </div>
      )}
    </Async>
  );
}

function stageCaption(status) {
  const i = stageIndex(status);
  return i >= 0 ? `Stage ${i + 1} of ${STAGES.length}` : 'Ended';
}

export default function Applications() {
  const toast = useToast();
  const list = usePagedList('/applications/my', {}, { sort: 'appliedAt,desc' });
  const [history, setHistory] = useState(null);
  const [action, setAction] = useState(null); // {app, kind}
  const [busy, setBusy] = useState(false);

  const run = async () => {
    setBusy(true);
    try {
      if (action.kind === 'withdraw') await api.post(`/applications/${action.app.id}/withdraw`);
      else await api.put(`/applications/${action.app.id}/status`, { status: action.kind === 'accept' ? 'ACCEPTED' : 'DECLINED' });
      toast.success('Application updated');
      setAction(null);
      list.reload();
    } catch (e) { toast.error(errorMessage(e)); } finally { setBusy(false); }
  };

  const labels = { withdraw: 'Withdraw this application?', accept: 'Accept this offer? You cannot accept another offer afterwards.', decline: 'Decline this offer?' };
  const d = list.data;

  return (
    <>
      <PageHeader title="My applications" subtitle="Track every application and respond to offers." />
      {list.loading && !d ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : !d?.content.length ? (
        <EmptyState icon="send" title="You have not applied to any jobs" text="Browse open jobs and apply." action={<Link to="/student/jobs" className="btn btn-primary">Find jobs</Link>} />
      ) : (
        <div className={`viz-frame ${list.loading ? 'is-stale' : ''}`}>
          <div className="job-list">
            {d.content.map((a) => (
              <article className="app-row" key={a.id}>
                <div className="min-w-0">
                  <h3 className="job-title"><Link to={`/student/jobs/${a.jobId}`}>{a.jobTitle}</Link></h3>
                  <p className="job-meta mb-2">{a.companyName}, applied {fmtDate(a.appliedAt)}</p>
                  {a.matchPercentage != null && <Chip>{a.matchPercentage}% match</Chip>}
                </div>
                <div>
                  <StageTrack status={a.status} />
                  <div className="stagecap d-flex align-items-center gap-2"><StatusBadge status={a.status} /><span>{stageCaption(a.status)}</span></div>
                </div>
                <div className="actions">
                  <button className="btn btn-sm btn-outline-secondary" onClick={() => setHistory(a)}>History</button>
                  {a.status === 'OFFERED' && (
                    <>
                      <button className="btn btn-sm btn-success" onClick={() => setAction({ app: a, kind: 'accept' })}>Accept offer</button>
                      <button className="btn btn-sm btn-outline-danger" onClick={() => setAction({ app: a, kind: 'decline' })}>Decline</button>
                    </>
                  )}
                  {a.canWithdraw && <button className="btn btn-sm btn-outline-danger" onClick={() => setAction({ app: a, kind: 'withdraw' })}>Withdraw</button>}
                </div>
              </article>
            ))}
          </div>
          <Pagination page={d.page} totalPages={d.totalPages} totalElements={d.totalElements} size={d.size} onPage={list.setPage} onSize={list.setSize} />
        </div>
      )}
      <Modal show={!!history} title={`History: ${history?.jobTitle}`} onClose={() => setHistory(null)}>
        {history && <History id={history.id} />}
      </Modal>
      <ConfirmModal show={!!action} danger={action?.kind !== 'accept'} busy={busy} title="Please confirm" message={action ? labels[action.kind] : ''}
        confirmText="Yes, continue" onConfirm={run} onCancel={() => setAction(null)} />
    </>
  );
}
