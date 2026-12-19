import { useState } from 'react';
import api, { downloadFile, errorMessage } from '../../api/client';
import { Async, ConfirmModal, DataTable, Modal, PageHeader } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime, fmtSize } from '../../utils/format';

export default function Backups() {
  const toast = useToast();
  const state = useFetch('/admin/backups');
  const [busy, setBusy] = useState(false);
  const [del, setDel] = useState(null);
  const [restore, setRestore] = useState(null);
  const [typed, setTyped] = useState('');

  const create = async () => {
    setBusy(true);
    try { const { data } = await api.post('/admin/backups'); toast.success(`Backup ${data.name} created`); state.reload(); } catch (e) { toast.error(errorMessage(e)); } finally { setBusy(false); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete(`/admin/backups/${encodeURIComponent(del.name)}`); toast.success('Backup deleted'); setDel(null); state.reload(); } catch (e) { toast.error(errorMessage(e)); setDel(null); } finally { setBusy(false); }
  };
  const doRestore = async () => {
    setBusy(true);
    try { const { data } = await api.post('/admin/backups/restore', { name: restore.name, confirm: typed }); toast.success(data.message); setRestore(null); } catch (e) { toast.error(errorMessage(e)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Backups" subtitle="Database dumps created with mysqldump (must be installed on the server)."
        actions={<button className="btn btn-primary" onClick={create} disabled={busy}>{busy ? <span className="spinner-border spinner-border-sm me-2" /> : <i className="bi bi-database-add me-1" />}Create backup</button>} />
      <div className="card border-0 shadow-sm"><div className="card-body">
        <Async state={state}>
          {(rows) => <DataTable rows={rows} rowKey="name" emptyTitle="No backups yet" emptyText="Create the first backup with the button above." columns={[
            { key: 'name', label: 'File' }, { key: 'sizeBytes', label: 'Size', render: (b) => fmtSize(b.sizeBytes) }, { key: 'createdAt', label: 'Created', render: (b) => fmtDateTime(b.createdAt) },
            { key: 'actions', label: '', render: (b) => (
              <div className="btn-group btn-group-sm">
                <button className="btn btn-outline-secondary" onClick={() => downloadFile(`/admin/backups/${encodeURIComponent(b.name)}/download`, null, b.name).catch((e) => toast.error(errorMessage(e)))}><i className="bi bi-download" /></button>
                <button className="btn btn-outline-warning" onClick={() => { setRestore(b); setTyped(''); }}>Restore</button>
                <button className="btn btn-outline-danger" onClick={() => setDel(b)}><i className="bi bi-trash" /></button>
              </div>
            ) },
          ]} />}
        </Async>
      </div></div>
      <ConfirmModal show={!!del} danger busy={busy} message={`Delete backup ${del?.name}?`} confirmText="Delete" onConfirm={remove} onCancel={() => setDel(null)} />
      <Modal show={!!restore} title="Restore database" onClose={() => setRestore(null)}
        footer={<><button className="btn btn-outline-secondary" onClick={() => setRestore(null)}>Cancel</button><button className="btn btn-danger" disabled={busy || typed !== 'RESTORE'} onClick={doRestore}>Restore</button></>}>
        <div className="alert alert-danger">Restoring <strong>{restore?.name}</strong> overwrites current data with the contents of the backup. This cannot be undone.</div>
        <label className="form-label" htmlFor="rc">Type <code>RESTORE</code> to confirm</label>
        <input id="rc" className="form-control" value={typed} onChange={(e) => setTyped(e.target.value)} autoComplete="off" />
      </Modal>
    </>
  );
}
