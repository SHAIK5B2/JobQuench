import { useState } from 'react';
import api, { errorMessage } from '../../api/client';
import { Card, EmptyState, ErrorState, Loader, Modal, PageHeader, Pagination, StatusBadge, SubmitButton } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime } from '../../utils/format';

function SurveyForm({ surveyId, onClose, onDone }) {
  const toast = useToast();
  const survey = useFetch(`/surveys/${surveyId}`);
  const [answers, setAnswers] = useState({});
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const s = survey.data;

  const setAnswer = (qid, patch) => setAnswers((a) => ({ ...a, [qid]: { ...a[qid], ...patch } }));
  const isEmpty = (a) => !a || (a.optionId == null && a.rating == null && !(a.text || '').trim());

  const submit = async (e) => {
    e.preventDefault();
    const errs = {};
    s.questions.forEach((q) => { if (q.required && isEmpty(answers[q.id])) errs[q.id] = 'This question is required'; });
    setErrors(errs);
    if (Object.keys(errs).length) return;
    setBusy(true);
    try {
      const payload = s.questions.filter((q) => !isEmpty(answers[q.id])).map((q) => {
        const a = answers[q.id];
        return { questionId: q.id, optionId: a.optionId ?? null, rating: a.rating ?? null, text: (a.text || '').trim() || null };
      });
      await api.post(`/surveys/${surveyId}/respond`, { answers: payload });
      toast.success('Thank you, your response was recorded');
      onDone();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal show title={s?.title || 'Survey'} onClose={onClose} size="lg">
      {survey.loading && !s ? <Loader /> : survey.error ? <ErrorState message={survey.error} onRetry={survey.reload} /> : s && (
        <form onSubmit={submit}>
          {s.description && <p className="text-muted">{s.description}</p>}
          {s.questions.map((q, i) => (
            <div className="mb-4" key={q.id}>
              <div className="fw-medium mb-2">{i + 1}. {q.text}{q.required && <span className="text-danger"> *</span>}</div>
              {q.type === 'RATING' && (
                <div className="d-flex gap-2">
                  {[1, 2, 3, 4, 5].map((n) => (
                    <button type="button" key={n} className={`btn btn-sm ${answers[q.id]?.rating === n ? 'btn-primary' : 'btn-outline-primary'}`}
                      onClick={() => setAnswer(q.id, { rating: n })}>{n}</button>
                  ))}
                </div>
              )}
              {q.type === 'MULTIPLE_CHOICE' && q.options.map((o) => (
                <div className="form-check" key={o.id}>
                  <input className="form-check-input" type="radio" name={`q${q.id}`} id={`o${o.id}`} checked={answers[q.id]?.optionId === o.id} onChange={() => setAnswer(q.id, { optionId: o.id })} />
                  <label className="form-check-label" htmlFor={`o${o.id}`}>{o.text}</label>
                </div>
              ))}
              {q.type === 'YES_NO' && ['YES', 'NO'].map((v) => (
                <div className="form-check form-check-inline" key={v}>
                  <input className="form-check-input" type="radio" name={`q${q.id}`} id={`q${q.id}${v}`} checked={answers[q.id]?.text === v} onChange={() => setAnswer(q.id, { text: v })} />
                  <label className="form-check-label" htmlFor={`q${q.id}${v}`}>{v === 'YES' ? 'Yes' : 'No'}</label>
                </div>
              ))}
              {q.type === 'TEXT' && <textarea className="form-control" rows={3} maxLength={2000} value={answers[q.id]?.text || ''} onChange={(e) => setAnswer(q.id, { text: e.target.value })} />}
              {errors[q.id] && <div className="invalid-feedback d-block">{errors[q.id]}</div>}
            </div>
          ))}
          <div className="text-end"><SubmitButton busy={busy}>Submit response</SubmitButton></div>
        </form>
      )}
    </Modal>
  );
}

export default function Surveys() {
  const list = usePagedList('/surveys', {}, { size: 10 });
  const [openId, setOpenId] = useState(null);
  const d = list.data;
  return (
    <>
      <PageHeader title="Surveys" subtitle="Share your opinion to help improve campus placements" />
      {list.loading && !d ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : !d?.content.length ? (
        <EmptyState icon="clipboard-check" title="No surveys available" text="New surveys from the placement office will appear here." />
      ) : (
        <>
          <div className="row g-3">
            {d.content.map((s) => (
              <div className="col-md-6" key={s.id}>
                <Card className="h-100">
                  <div className="d-flex justify-content-between"><h2 className="h6">{s.title}</h2><StatusBadge status={s.status} /></div>
                  {s.description && <p className="text-muted small">{s.description}</p>}
                  <div className="small text-muted mb-3">{s.questionCount} question(s){s.deadline && <> &middot; closes {fmtDateTime(s.deadline)}</>}</div>
                  {s.responded ? <span className="badge text-bg-success"><i className="bi bi-check2-circle me-1" />You have responded</span>
                    : <button className="btn btn-primary btn-sm" onClick={() => setOpenId(s.id)}>Take survey</button>}
                </Card>
              </div>
            ))}
          </div>
          <Pagination page={d.page} totalPages={d.totalPages} totalElements={d.totalElements} size={d.size} onPage={list.setPage} />
        </>
      )}
      {openId && <SurveyForm surveyId={openId} onClose={() => setOpenId(null)} onDone={() => { setOpenId(null); list.reload(); }} />}
    </>
  );
}
