import { useState } from 'react';
import api, { errorMessage } from '../../api/client';
import { Card, ConfirmModal, Modal, PageHeader, PagedTable, SubmitButton, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate, pretty } from '../../utils/format';

export default function ReviewModeration() {
  const toast = useToast();
  const list = usePagedList('/reviews', { moderation: true }, { size: 10 });
  const [target, setTarget] = useState(null); // { review, hide }
  const [note, setNote] = useState('');
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);

  const moderate = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.post(`/reviews/${target.review.id}/moderate`, { hidden: target.hide, note: note.trim() || null });
      toast.success(target.hide ? 'Review hidden' : 'Review restored');
      setTarget(null);
      setNote('');
      list.reload();
    } catch (ex) {
      toast.error(errorMessage(ex));
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    setBusy(true);
    try {
      await api.delete(`/reviews/${del.id}`);
      toast.success('Review deleted');
      setDel(null);
      list.reload();
    } catch (ex) {
      toast.error(errorMessage(ex));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader title="Review Moderation" subtitle="Reviews that were reported by users or are currently hidden." />
      <Card>
        <PagedTable
          list={list}
          emptyTitle="Nothing to moderate"
          emptyText="Reported and hidden reviews appear here."
          columns={[
            { key: 'createdAt', label: 'Date', render: (r) => fmtDate(r.createdAt) },
            { key: 'companyName', label: 'Company' },
            { key: 'author', label: 'Author', render: (r) => <>{r.authorName}<div className="small text-muted">{pretty(r.authorRole)}</div></> },
            { key: 'rating', label: 'Rating', render: (r) => `${r.rating} / 5` },
            { key: 'reviewText', label: 'Review', render: (r) => <span style={{ whiteSpace: 'pre-wrap' }}>{r.reviewText || '-'}</span> },
            { key: 'state', label: 'State', render: (r) => (<>{r.hidden && <span className="badge text-bg-secondary me-1">Hidden</span>}{r.flagged && <span className="badge text-bg-warning">Reported</span>}</>) },
            {
              key: 'a', label: '', className: 'text-nowrap',
              render: (r) => (
                <>
                  {r.hidden
                    ? <button className="btn btn-sm btn-outline-success me-1" onClick={() => { setTarget({ review: r, hide: false }); setNote(''); }}>Restore</button>
                    : <button className="btn btn-sm btn-outline-warning me-1" onClick={() => { setTarget({ review: r, hide: true }); setNote(''); }}>Hide</button>}
                  {r.flagged && !r.hidden && <button className="btn btn-sm btn-outline-secondary me-1" onClick={() => { setTarget({ review: r, hide: false }); setNote(''); }}>Dismiss report</button>}
                  <button className="btn btn-sm btn-outline-danger" onClick={() => setDel(r)}><i className="bi bi-trash" /></button>
                </>
              ),
            },
          ]}
        />
      </Card>
      <Modal show={!!target} title={target?.hide ? 'Hide review' : 'Restore review'} onClose={() => setTarget(null)}>
        <form onSubmit={moderate}>
          <TextArea label="Moderation note" rows={3} value={note} maxLength={500} help="Optional, visible to staff" onChange={setNote} />
          <div className="text-end"><SubmitButton busy={busy}>{target?.hide ? 'Hide review' : 'Restore review'}</SubmitButton></div>
        </form>
      </Modal>
      <ConfirmModal show={!!del} danger busy={busy} title="Delete review" message="Permanently delete this review?" confirmText="Delete" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
