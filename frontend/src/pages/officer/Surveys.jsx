import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { ConfirmModal, Loader, Modal, PagedTable, PageHeader, SelectField, StatusBadge, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime, pretty } from '../../utils/format';

const TYPES = ['RATING', 'MULTIPLE_CHOICE', 'YES_NO', 'TEXT'];
const ROLES = ['STUDENT', 'RECRUITER', 'ALUMNI'];
const newQ = () => ({ text: '', type: 'RATING', required: true, options: ['', ''] });

export default function OfficerSurveys() {
  const toast = useToast();
  const [status, setStatus] = useState('');
  const list = usePagedList('/surveys', { status });
  const [edit, setEdit] = useState(null);
  const [form, setForm] = useState({ title: '', description: '', targetRole: 'STUDENT', deadline: '', questions: [newQ()] });
  const [errors, setErrors] = useState({});
  const [confirm, setConfirm] = useState(null);
  const [results, setResults] = useState(null);
  const [busy, setBusy] = useState(false);

  const open = async (s) => {
    setErrors({});
    if (!s) { setForm({ title: '', description: '', targetRole: 'STUDENT', deadline: '', questions: [newQ()] }); setEdit({}); return; }
    try {
      const { data } = await api.get(`/surveys/${s.id}`);
      setForm({ title: data.title, description: data.description || '', targetRole: data.targetRole || 'STUDENT', deadline: data.deadline ? data.deadline.slice(0, 16) : '',
        questions: data.questions.map((q) => ({ text: q.text, type: q.type, required: q.required, options: q.options.length ? q.options.map((o) => o.text) : ['', ''] })) });
      setEdit(data);
    } catch (e) { toast.error(errorMessage(e)); }
  };
  const setQ = (i, patch) => setForm((f) => ({ ...f, questions: f.questions.map((q, j) => (j === i ? { ...q, ...patch } : q)) }));

  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.title.trim()) er.title = 'Title is required';
    if (form.deadline && new Date(form.deadline) <= new Date()) er.deadline = 'Deadline must be in the future';
    form.questions.forEach((q, i) => {
      if (!q.text.trim()) er[`q${i}`] = 'Question text is required';
      else if (q.type === 'MULTIPLE_CHOICE' && q.options.filter((o) => o.trim()).length < 2) er[`q${i}`] = 'Provide at least two options';
    });
    setErrors(er);
    if (Object.keys(er).length) return;
    const body = {
      title: form.title.trim(), description: form.description.trim() || null, targetRole: form.targetRole, deadline: form.deadline ? `${form.deadline}:00` : null,
      questions: form.questions.map((q) => ({ text: q.text.trim(), type: q.type, required: q.required, options: q.type === 'MULTIPLE_CHOICE' ? q.options.map((o) => o.trim()).filter(Boolean) : [] })),
    };
    setBusy(true);
    try {
      if (edit.id) await api.put(`/surveys/${edit.id}`, body); else await api.post('/surveys', body);
      toast.success('Survey saved'); setEdit(null); list.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const run = async () => {
    setBusy(true);
    try {
      if (confirm.kind === 'delete') await api.delete(`/surveys/${confirm.s.id}`); else await api.post(`/surveys/${confirm.s.id}/${confirm.kind}`);
      toast.success('Survey updated'); setConfirm(null); list.reload();
    } catch (err) { toast.error(errorMessage(err)); setConfirm(null); } finally { setBusy(false); }
  };
  const showResults = async (s) => {
    try { const { data } = await api.get(`/surveys/${s.id}/results`); setResults(data); } catch (e) { toast.error(errorMessage(e)); }
  };
  const msg = { publish: 'Publish this survey? Respondents will be notified and it can no longer be edited.', close: 'Close this survey to new responses?', delete: 'Delete this survey and all of its responses?' };

  return (
    <>
      <PageHeader title="Surveys" subtitle="Collect feedback from students, recruiters and alumni." actions={<button className="btn btn-primary" onClick={() => open(null)}><i className="bi bi-plus-lg me-1" />New survey</button>} />
      <div className="row g-2 mb-3"><SelectField className="col-md-3 mb-0" value={status} placeholder="All statuses" options={['DRAFT', 'PUBLISHED', 'CLOSED']} onChange={setStatus} /></div>
      <div className="card border-0 shadow-sm"><div className="card-body">
        <PagedTable list={list} emptyTitle="No surveys yet" columns={[
          { key: 'title', label: 'Title' }, { key: 'targetRole', label: 'Audience', render: (s) => pretty(s.targetRole) }, { key: 'status', label: 'Status', render: (s) => <StatusBadge status={s.status} /> },
          { key: 'questionCount', label: 'Questions' }, { key: 'responseCount', label: 'Responses' }, { key: 'deadline', label: 'Deadline', render: (s) => fmtDateTime(s.deadline) },
          { key: 'actions', label: '', render: (s) => (
            <div className="btn-group btn-group-sm">
              {s.status === 'DRAFT' && <button className="btn btn-outline-primary" onClick={() => open(s)}>Edit</button>}
              {s.status === 'DRAFT' && <button className="btn btn-outline-success" onClick={() => setConfirm({ s, kind: 'publish' })}>Publish</button>}
              {s.status === 'PUBLISHED' && <button className="btn btn-outline-warning" onClick={() => setConfirm({ s, kind: 'close' })}>Close</button>}
              {s.status !== 'DRAFT' && <button className="btn btn-outline-secondary" onClick={() => showResults(s)}>Results</button>}
              <button className="btn btn-outline-danger" onClick={() => setConfirm({ s, kind: 'delete' })}><i className="bi bi-trash" /></button>
            </div>
          ) },
        ]} />
      </div></div>

      <Modal show={!!edit} size="lg" title={edit?.id ? 'Edit survey' : 'New survey'} onClose={() => setEdit(null)}>
        <form onSubmit={save}>
          <TextField label="Title" required value={form.title} error={errors.title} onChange={(v) => setForm({ ...form, title: v })} />
          <TextArea label="Description" rows={2} value={form.description} onChange={(v) => setForm({ ...form, description: v })} />
          <div className="row">
            <SelectField className="col-md-6" label="Audience" value={form.targetRole} options={ROLES} onChange={(v) => setForm({ ...form, targetRole: v })} />
            <TextField className="col-md-6" label="Deadline" type="datetime-local" value={form.deadline} error={errors.deadline} onChange={(v) => setForm({ ...form, deadline: v })} />
          </div>
          <h6 className="mt-2">Questions</h6>
          {form.questions.map((q, i) => (
            <div className="border rounded p-3 mb-2" key={i}>
              <div className="row">
                <TextField className="col-md-7" label={`Question ${i + 1}`} value={q.text} error={errors[`q${i}`]} onChange={(v) => setQ(i, { text: v })} />
                <SelectField className="col-md-3" label="Type" value={q.type} options={TYPES} onChange={(v) => setQ(i, { type: v })} />
                <div className="col-md-2 d-flex align-items-center"><div className="form-check mt-3"><input id={`rq${i}`} className="form-check-input" type="checkbox" checked={q.required} onChange={(e) => setQ(i, { required: e.target.checked })} /><label htmlFor={`rq${i}`} className="form-check-label">Required</label></div></div>
              </div>
              {q.type === 'MULTIPLE_CHOICE' && (
                <div>
                  {q.options.map((o, k) => (
                    <div className="input-group input-group-sm mb-1" key={k}>
                      <input className="form-control" value={o} placeholder={`Option ${k + 1}`} onChange={(e) => setQ(i, { options: q.options.map((x, m) => (m === k ? e.target.value : x)) })} />
                      <button type="button" className="btn btn-outline-danger" disabled={q.options.length <= 2} onClick={() => setQ(i, { options: q.options.filter((_, m) => m !== k) })}>×</button>
                    </div>
                  ))}
                  <button type="button" className="btn btn-sm btn-link" onClick={() => setQ(i, { options: [...q.options, ''] })}>Add option</button>
                </div>
              )}
              <button type="button" className="btn btn-sm btn-outline-danger mt-1" disabled={form.questions.length === 1} onClick={() => setForm({ ...form, questions: form.questions.filter((_, j) => j !== i) })}>Remove question</button>
            </div>
          ))}
          <button type="button" className="btn btn-outline-primary btn-sm mb-3" disabled={form.questions.length >= 40} onClick={() => setForm({ ...form, questions: [...form.questions, newQ()] })}>Add question</button>
          <div className="text-end"><SubmitButton busy={busy}>Save survey</SubmitButton></div>
        </form>
      </Modal>

      <ConfirmModal show={!!confirm} danger={confirm?.kind === 'delete'} busy={busy} message={confirm ? msg[confirm.kind] : ''} onConfirm={run} onCancel={() => setConfirm(null)} />

      <Modal show={!!results} size="lg" title={results ? `Results: ${results.title}` : ''} onClose={() => setResults(null)}>
        {results && (results.totalResponses === 0 ? <p className="text-muted mb-0">No responses yet.</p> : (
          <>
            <p className="text-muted">{results.totalResponses} response(s)</p>
            {results.questions.map((q) => (
              <div key={q.questionId} className="mb-3">
                <div className="fw-medium">{q.text} <span className="text-muted small">({q.answered} answered)</span></div>
                {q.averageRating != null && <div>Average rating: <strong>{q.averageRating.toFixed(2)}</strong> / 5</div>}
                {q.optionCounts && Object.entries(q.optionCounts).map(([k, v]) => <div key={k} className="small">{k}: {v}</div>)}
                {q.textAnswers?.length > 0 && <ul className="small mb-0">{q.textAnswers.map((t, i) => <li key={i}>{t}</li>)}</ul>}
              </div>
            ))}
          </>
        ))}
      </Modal>
    </>
  );
}
