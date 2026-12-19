import { useRef, useState } from 'react';
import api, { downloadFile, errorMessage } from '../../api/client';
import { Async, Card, ConfirmModal, DataTable, PageHeader, SelectField, StatusBadge, SubmitButton, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime, fmtSize, pretty } from '../../utils/format';
import { DOCUMENT_TYPES } from '../../utils/transitions';

export default function Resumes() {
  const toast = useToast();
  const me = useFetch('/students/me');
  const resumes = useFetch(me.data ? `/students/${me.data.id}/resumes` : null, null, { enabled: !!me.data });
  const docs = useFetch('/documents/my');
  const resumeInput = useRef(null);
  const [busy, setBusy] = useState(false);
  const [doc, setDoc] = useState({ type: 'CERTIFICATE', title: '', file: null });
  const [docBusy, setDocBusy] = useState(false);
  const [remove, setRemove] = useState(null);

  const uploadResume = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) { toast.error('The file is larger than 5 MB.'); e.target.value = ''; return; }
    const fd = new FormData();
    fd.append('file', file);
    setBusy(true);
    try {
      await api.post(`/students/${me.data.id}/resume`, fd);
      toast.success('Resume uploaded');
      resumes.reload();
      me.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); e.target.value = ''; }
  };

  const uploadDoc = async (e) => {
    e.preventDefault();
    if (!doc.file) { toast.error('Choose a file to upload.'); return; }
    const fd = new FormData();
    fd.append('file', doc.file);
    fd.append('type', doc.type);
    if (doc.title.trim()) fd.append('title', doc.title.trim());
    setDocBusy(true);
    try {
      await api.post('/documents', fd);
      toast.success('Document uploaded and sent for verification');
      setDoc({ type: 'CERTIFICATE', title: '', file: null });
      e.target.reset();
      docs.reload();
    } catch (err) { toast.error(errorMessage(err)); } finally { setDocBusy(false); }
  };

  const deleteDoc = async () => {
    try {
      await api.delete(`/documents/${remove.id}`);
      toast.success('Document deleted');
      setRemove(null);
      docs.reload();
    } catch (err) { toast.error(errorMessage(err)); setRemove(null); }
  };

  return (
    <>
      <PageHeader title="Resumes & Documents" subtitle="Upload your resume (PDF only, up to 5 MB) and supporting certificates for verification." />
      <div className="row g-4">
        <div className="col-lg-6">
          <Card title="Resume" actions={(
            <>
              <input ref={resumeInput} type="file" accept=".pdf" hidden onChange={uploadResume} />
              <button className="btn btn-sm btn-primary" disabled={busy || !me.data} onClick={() => resumeInput.current.click()}>
                {busy && <span className="spinner-border spinner-border-sm me-2" />}<i className="bi bi-upload me-1" />Upload new
              </button>
            </>
          )}>
            <Async state={resumes}>
              {(rows) => (
                <>
                  {rows.some((r) => r.fileAvailable === false) && (
                    <div className="alert alert-warning small">Some resume files are missing on the server. Upload your resume again so recruiters can open it.</div>
                  )}
                  <DataTable rows={rows} emptyTitle="No resume uploaded yet" emptyText="Upload a resume to apply for jobs." columns={[
                    { key: 'originalName', label: 'File', render: (r) => <>{r.originalName} {r.active && <span className="badge text-bg-success ms-1">Active</span>}{r.fileAvailable === false && <span className="badge text-bg-danger ms-1">File missing</span>}</> },
                    { key: 'sizeBytes', label: 'Size', render: (r) => fmtSize(r.sizeBytes) },
                    { key: 'uploadedAt', label: 'Uploaded', render: (r) => fmtDateTime(r.uploadedAt) },
                    { key: 'dl', label: '', render: (r) => (
                      <button className="btn btn-sm btn-outline-primary" onClick={() => downloadFile(`/students/${me.data.id}/resume/download`, { resumeId: r.id }, r.originalName).catch((e) => toast.error(errorMessage(e)))}>
                        <i className="bi bi-download" />
                      </button>
                    ) },
                  ]} />
                </>
              )}
            </Async>
          </Card>
        </div>
        <div className="col-lg-6">
          <Card title="Upload a document">
            <form onSubmit={uploadDoc}>
              <div className="row">
                <SelectField className="col-md-5" label="Type" value={doc.type} options={DOCUMENT_TYPES} onChange={(v) => setDoc({ ...doc, type: v })} />
                <TextField className="col-md-7" label="Title" value={doc.title} maxLength={150} onChange={(v) => setDoc({ ...doc, title: v })} />
              </div>
              <div className="mb-3">
                <input type="file" className="form-control" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setDoc({ ...doc, file: e.target.files?.[0] || null })} />
              </div>
              <SubmitButton busy={docBusy}>Upload</SubmitButton>
            </form>
          </Card>
        </div>
        <div className="col-12">
          <Card title="My documents">
            <Async state={docs}>
              {(rows) => (
                <DataTable rows={rows} emptyTitle="No documents" columns={[
                  { key: 'title', label: 'Title' },
                  { key: 'type', label: 'Type', render: (r) => pretty(r.type) },
                  { key: 'originalName', label: 'File' },
                  { key: 'sizeBytes', label: 'Size', render: (r) => fmtSize(r.sizeBytes) },
                  { key: 'verificationStatus', label: 'Verification', render: (r) => <StatusBadge status={r.verificationStatus} /> },
                  { key: 'uploadedAt', label: 'Uploaded', render: (r) => fmtDateTime(r.uploadedAt) },
                  { key: 'actions', label: '', render: (r) => (
                    <div className="btn-group btn-group-sm">
                      <button className="btn btn-outline-primary" title="Download" onClick={() => downloadFile(`/documents/${r.id}/download`, null, r.originalName).catch((e) => toast.error(errorMessage(e)))}><i className="bi bi-download" /></button>
                      <button className="btn btn-outline-danger" title="Delete" onClick={() => setRemove(r)}><i className="bi bi-trash" /></button>
                    </div>
                  ) },
                ]} />
              )}
            </Async>
          </Card>
        </div>
      </div>
      <ConfirmModal show={!!remove} danger title="Delete document" message={`Delete "${remove?.title || remove?.originalName}"?`} confirmText="Delete" onConfirm={deleteDoc} onCancel={() => setRemove(null)} />
    </>
  );
}
