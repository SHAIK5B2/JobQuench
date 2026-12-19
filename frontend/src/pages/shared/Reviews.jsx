import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Card, ConfirmModal, EmptyState, ErrorState, Loader, Modal, PageHeader, Pagination, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { fmtDate, pretty } from '../../utils/format';

const DIFFICULTY = ['EASY', 'MEDIUM', 'HARD'];

function Stars({ value }) {
  return (
    <span className="text-warning" aria-label={`${value} out of 5`}>
      {[1, 2, 3, 4, 5].map((i) => <i key={i} className={`bi bi-star${i <= value ? '-fill' : ''}`} />)}
    </span>
  );
}

const EMPTY = { companyId: '', jobRole: '', rating: '5', reviewText: '', withInterview: false, difficulty: 'MEDIUM', technicalQuestions: '', hrExperience: '', experienceText: '' };

function ReviewForm({ show, review, companies, onClose, onSaved }) {
  const toast = useToast();
  const editing = !!review;
  const [form, setForm] = useState(() => (review ? {
    companyId: String(review.companyId), jobRole: review.jobRole || '', rating: String(review.rating), reviewText: review.reviewText || '',
    withInterview: !!review.interview, difficulty: review.interview?.difficulty || 'MEDIUM', technicalQuestions: review.interview?.technicalQuestions || '',
    hrExperience: review.interview?.hrExperience || '', experienceText: review.interview?.experienceText || '',
  } : EMPTY));
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    const errs = {};
    if (!form.companyId) errs.companyId = 'Select a company';
    if (!form.reviewText.trim() && !form.jobRole.trim()) errs.reviewText = 'Write a short review';
    setErrors(errs);
    if (Object.keys(errs).length) return;
    setBusy(true);
    const body = {
      companyId: Number(form.companyId), jobRole: form.jobRole.trim() || null, rating: Number(form.rating), reviewText: form.reviewText.trim() || null,
      interview: form.withInterview ? {
        difficulty: form.difficulty, technicalQuestions: form.technicalQuestions.trim() || null,
        hrExperience: form.hrExperience.trim() || null, experienceText: form.experienceText.trim() || null,
      } : null,
    };
    try {
      if (editing) await api.put(`/reviews/${review.id}`, body); else await api.post('/reviews', body);
      toast.success(editing ? 'Review updated' : 'Review published');
      onSaved();
    } catch (err) {
      setErrors(fieldErrors(err));
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal show={show} title={editing ? 'Edit review' : 'Write a review'} onClose={onClose} size="lg">
      <form onSubmit={submit}>
        <div className="row">
          <SelectField className="col-md-6" label="Company" required placeholder="Select company" disabled={editing} value={form.companyId} error={errors.companyId}
            options={(companies || []).map((c) => ({ value: c.id, label: c.name }))} onChange={set('companyId')} />
          <TextField className="col-md-6" label="Job role" maxLength={120} value={form.jobRole} onChange={set('jobRole')} />
          <SelectField className="col-md-4" label="Rating" required value={form.rating} options={[5, 4, 3, 2, 1].map((n) => ({ value: n, label: `${n} - ${['', 'Poor', 'Fair', 'Good', 'Very good', 'Excellent'][n]}` }))} onChange={set('rating')} />
        </div>
        <TextArea label="Your review" maxLength={4000} rows={4} value={form.reviewText} error={errors.reviewText || errors.reviewText} onChange={set('reviewText')} />
        <div className="form-check mb-3">
          <input className="form-check-input" type="checkbox" id="withInterview" checked={form.withInterview} onChange={(e) => set('withInterview')(e.target.checked)} />
          <label className="form-check-label" htmlFor="withInterview">Share my interview experience</label>
        </div>
        {form.withInterview && (
          <div className="border rounded p-3 mb-3 bg-light">
            <SelectField label="Difficulty" value={form.difficulty} options={DIFFICULTY} onChange={set('difficulty')} />
            <TextArea label="Technical questions" maxLength={4000} value={form.technicalQuestions} onChange={set('technicalQuestions')} />
            <TextArea label="HR round" maxLength={4000} value={form.hrExperience} onChange={set('hrExperience')} />
            <TextArea label="Overall experience" maxLength={4000} value={form.experienceText} onChange={set('experienceText')} />
          </div>
        )}
        <div className="text-end"><SubmitButton busy={busy}>{editing ? 'Save changes' : 'Publish review'}</SubmitButton></div>
      </form>
    </Modal>
  );
}

export default function Reviews() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canWrite = hasRole('STUDENT', 'ALUMNI');
  const companies = useFetch('/lookups/companies');
  const [filters, setFilters] = useState({ companyId: '', jobRole: '', interviewOnly: false });
  const list = usePagedList('/reviews', filters, { size: 6 });
  const summary = useFetch(filters.companyId ? `/reviews/company/${filters.companyId}/summary` : null, null, { enabled: !!filters.companyId });
  const [formState, setFormState] = useState({ open: false, review: null });
  const [toDelete, setToDelete] = useState(null);
  const [busy, setBusy] = useState(false);

  const afterChange = () => { list.reload(); if (filters.companyId) summary.reload(); };
  const remove = async () => {
    setBusy(true);
    try {
      await api.delete(`/reviews/${toDelete.id}`);
      toast.success('Review deleted');
      afterChange();
    } catch (e) {
      toast.error(errorMessage(e));
    } finally {
      setBusy(false);
      setToDelete(null);
    }
  };
  const report = async (r) => {
    try {
      await api.post(`/reviews/${r.id}/report`);
      toast.success('Thanks, the review was reported to the placement office');
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  const d = list.data;
  return (
    <>
      <PageHeader title="Company reviews" subtitle="Ratings and interview experiences shared by students and alumni"
        actions={canWrite && <button className="btn btn-primary" onClick={() => setFormState({ open: true, review: null })}><i className="bi bi-plus-lg me-1" />Write a review</button>} />
      <Card className="mb-3">
        <div className="row g-2 align-items-end">
          <SelectField className="col-md-4 mb-0" label="Company" placeholder="All companies" value={filters.companyId}
            options={(companies.data || []).map((c) => ({ value: c.id, label: c.name }))} onChange={(v) => setFilters({ ...filters, companyId: v })} />
          <TextField className="col-md-4 mb-0" label="Job role" value={filters.jobRole} onChange={(v) => setFilters({ ...filters, jobRole: v })} />
          <div className="col-md-4 form-check ms-2 mb-2">
            <input className="form-check-input" type="checkbox" id="intOnly" checked={filters.interviewOnly} onChange={(e) => setFilters({ ...filters, interviewOnly: e.target.checked })} />
            <label className="form-check-label" htmlFor="intOnly">Only with interview experience</label>
          </div>
        </div>
        {filters.companyId && summary.data && (
          <div className="mt-3 alert alert-primary mb-0">
            <strong>{summary.data.companyName}</strong>: {summary.data.averageRating === null ? 'no ratings yet' : <><Stars value={Math.round(summary.data.averageRating)} /> {summary.data.averageRating} / 5</>} ({summary.data.reviewCount} review{summary.data.reviewCount === 1 ? '' : 's'})
          </div>
        )}
      </Card>

      {list.loading && !d ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : !d?.content.length ? (
        <EmptyState icon="star" title="No reviews found" text="Be the first to share your experience." />
      ) : (
        <>
          <div className="row g-3">
            {d.content.map((r) => (
              <div className="col-lg-6" key={r.id}>
                <div className="card border-0 shadow-sm h-100"><div className="card-body">
                  <div className="d-flex justify-content-between">
                    <div>
                      <h2 className="h6 mb-0">{r.companyName}{r.jobRole && <span className="text-muted fw-normal"> - {r.jobRole}</span>}</h2>
                      <Stars value={r.rating} />
                    </div>
                    <small className="text-muted">{fmtDate(r.createdAt)}</small>
                  </div>
                  {r.reviewText && <p className="mt-2 mb-2">{r.reviewText}</p>}
                  {r.interview && (
                    <div className="border-top pt-2 small">
                      <div className="fw-semibold">Interview experience <span className="badge text-bg-secondary ms-1">{pretty(r.interview.difficulty)}</span></div>
                      {r.interview.technicalQuestions && <div><strong>Technical:</strong> {r.interview.technicalQuestions}</div>}
                      {r.interview.hrExperience && <div><strong>HR:</strong> {r.interview.hrExperience}</div>}
                      {r.interview.experienceText && <div>{r.interview.experienceText}</div>}
                    </div>
                  )}
                  <div className="d-flex justify-content-between align-items-center mt-2">
                    <small className="text-muted">by {r.authorName}{r.authorRole && ` (${pretty(r.authorRole)})`}</small>
                    <div className="btn-group btn-group-sm">
                      {r.mine ? (
                        <>
                          <button className="btn btn-outline-primary" onClick={() => setFormState({ open: true, review: r })}>Edit</button>
                          <button className="btn btn-outline-danger" onClick={() => setToDelete(r)}>Delete</button>
                        </>
                      ) : (
                        <button className="btn btn-outline-secondary" onClick={() => report(r)}><i className="bi bi-flag me-1" />Report</button>
                      )}
                    </div>
                  </div>
                </div></div>
              </div>
            ))}
          </div>
          <Pagination page={d.page} totalPages={d.totalPages} totalElements={d.totalElements} size={d.size} onPage={list.setPage} />
        </>
      )}
      {formState.open && (
        <ReviewForm show key={formState.review?.id || 'new'} review={formState.review} companies={companies.data}
          onClose={() => setFormState({ open: false, review: null })} onSaved={() => { setFormState({ open: false, review: null }); afterChange(); }} />
      )}
      <ConfirmModal show={!!toDelete} danger confirmText="Delete" message="Delete your review?" busy={busy} onConfirm={remove} onCancel={() => setToDelete(null)} />
    </>
  );
}
