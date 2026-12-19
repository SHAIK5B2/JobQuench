import { useState } from 'react';
import api, { downloadFile, errorMessage } from '../../api/client';
import { Modal, PagedTable, PageHeader, SearchInput, SelectField, StatusBadge, TextArea } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime, fmtSize, pretty } from '../../utils/format';
import { DOCUMENT_TYPES } from '../../utils/transitions';

export default function Documents() {
  const toast = useToast();
  const [f, setF] = useState({ q: '', status: 'PENDING', type: '' });
  const list = usePagedList('/documents', f, { sort: 'createdAt,desc' });
  const [target, setTarget] = useState(null);
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(false);

  const decide = async (status) => {
    if (status === 'REJECTED' && !remarks.trim()) { toast.error('Please explain why the document is rejected.'); return; }
    setBusy(true);
    try {
      await api.post(`/documents/${target.id}/verify`, { status, remarks: remarks.trim() || null });
      toast.success(status === 'VERIFIED' ? 'Document verified' : 'Document rejected');
      setTarget(null); list.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Document Verification" subtitle="Verify certificates and academic documents uploaded by students." />
      <div className="row g-2 mb-3">
        <div className="col-md-4"><SearchInput value={f.q} onChange={(v) => setF({ ...f, q: v })} placeholder="Search title or owner" /></div>
        <SelectField className="col-md-3 mb-0" value={f.status} placeholder="All statuses" options={['PENDING', 'VERIFIED', 'REJECTED']} onChange={(v) => setF({ ...f, status: v })} />
        <SelectField className="col-md-3 mb-0" value={f.type} placeholder="All types" options={DOCUMENT_TYPES} onChange={(v) => setF({ ...f, type: v })} />
      </div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No documents to show" columns={[
          { key: 'title', label: 'Title' }, { key: 'ownerName', label: 'Student', render: (d) => <>{d.ownerName}<div className="small text-muted">{d.ownerEmail}</div></> },
          { key: 'type', label: 'Type', render: (d) => pretty(d.type) }, { key: 'sizeBytes', label: 'Size', render: (d) => fmtSize(d.sizeBytes) },
          { key: 'uploadedAt', label: 'Uploaded', render: (d) => fmtDateTime(d.uploadedAt) }, { key: 'verificationStatus', label: 'Status', render: (d) => <StatusBadge status={d.verificationStatus} /> },
          { key: 'actions', label: '', render: (d) => (
            <div className="btn-group btn-group-sm">
              <button className="btn btn-outline-secondary" title="Download" onClick={() => downloadFile(`/documents/${d.id}/download`, null, d.originalName).catch((e) => toast.error(errorMessage(e)))}><i className="bi bi-download" /></button>
              <button className="btn btn-outline-primary" onClick={() => { setTarget(d); setRemarks(''); }}>Verify</button>
            </div>
          ) },
        ]} />
      </div></div>
      <Modal show={!!target} title={`Verify: ${target?.title || ''}`} onClose={() => setTarget(null)}
        footer={<><button className="btn btn-danger" disabled={busy} onClick={() => decide('REJECTED')}>Reject</button><button className="btn btn-success" disabled={busy} onClick={() => decide('VERIFIED')}>Verify</button></>}>
        <p className="small text-muted">Uploaded by {target?.ownerName}. Download the file to inspect it before deciding.</p>
        <TextArea label="Remarks (required when rejecting)" value={remarks} onChange={setRemarks} />
      </Modal>
    </>
  );
}
