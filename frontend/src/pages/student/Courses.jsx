import { useState } from 'react';
import api, { errorMessage } from '../../api/client';
import { Async, EmptyState, ErrorState, Loader, PageHeader, Pagination, SearchInput, SelectField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { pretty } from '../../utils/format';
import { Progress, Tabs } from './common';

const CATEGORIES = ['JAVA_PROGRAMMING', 'WEB_DEVELOPMENT', 'DATA_SCIENCE', 'CLOUD_COMPUTING', 'DATABASE_MANAGEMENT', 'APTITUDE', 'COMMUNICATION_SKILLS', 'INTERVIEW_PREPARATION'];
const LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'];

function CourseCard({ c, onChange }) {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const act = async (fn, msg) => {
    setBusy(true);
    try { await fn(); if (msg) toast.success(msg); onChange(); } catch (e) { toast.error(errorMessage(e)); } finally { setBusy(false); }
  };
  const p = c.progress;
  return (
    <div className="card border-0 shadow-sm h-100"><div className="card-body d-flex flex-column">
      <div className="d-flex justify-content-between align-items-start">
        <h2 className="h6">{c.title}</h2>
        <button className="btn btn-sm btn-link p-0" title={c.saved ? 'Remove from saved' : 'Save course'} disabled={busy}
          onClick={() => act(() => (c.saved ? api.delete(`/courses/${c.id}/save`) : api.post(`/courses/${c.id}/save`)))}>
          <i className={`bi bi-bookmark${c.saved ? '-fill' : ''} fs-5`} />
        </button>
      </div>
      <div className="mb-2 d-flex flex-wrap gap-1">
        <span className="badge text-bg-light border">{pretty(c.category)}</span>
        <span className="badge text-bg-light border">{pretty(c.difficulty)}</span>
        {c.skill && <span className="badge text-bg-primary">{c.skill}</span>}
        {c.durationHours && <span className="badge text-bg-light border">{c.durationHours} h</span>}
      </div>
      {c.description && <p className="small text-muted">{c.description}</p>}
      {c.careerRelevance && <p className="small"><i className="bi bi-briefcase me-1" />{c.careerRelevance}</p>}
      <div className="mt-auto">
        {p && (
          <div className="mb-2">
            <div className="d-flex justify-content-between small"><span>{pretty(p.status)}</span><span>{p.completedLessons}/{p.totalLessons} lessons</span></div>
            <Progress value={p.percent} color={p.status === 'COMPLETED' ? 'success' : 'primary'} />
          </div>
        )}
        <div className="d-flex flex-wrap gap-2">
          {c.courseUrl && <a className="btn btn-sm btn-outline-secondary" href={c.courseUrl} target="_blank" rel="noreferrer noopener">Open course</a>}
          {!p && <button className="btn btn-sm btn-primary" disabled={busy} onClick={() => act(() => api.post(`/courses/${c.id}/start`), 'Course started')}>Start</button>}
          {p && p.status !== 'COMPLETED' && <button className="btn btn-sm btn-primary" disabled={busy} onClick={() => act(() => api.post(`/courses/${c.id}/lessons/complete`), 'Lesson marked complete')}>Mark lesson complete</button>}
        </div>
      </div>
    </div></div>
  );
}

function Grid({ list }) {
  if (list.loading && !list.data) return <Loader />;
  if (list.error) return <ErrorState message={list.error} onRetry={list.reload} />;
  if (!list.data.content.length) return <EmptyState icon="journal-x" title="No courses found" />;
  return (
    <>
      <div className="row g-3">{list.data.content.map((c) => <div className="col-md-6 col-xl-4" key={c.id}><CourseCard c={c} onChange={list.reload} /></div>)}</div>
      <Pagination page={list.data.page} totalPages={list.data.totalPages} totalElements={list.data.totalElements} size={list.data.size} onPage={list.setPage} />
    </>
  );
}

export default function Courses() {
  const [tab, setTab] = useState('all');
  const [f, setF] = useState({ q: '', category: '', difficulty: '' });
  const filters = { ...f, savedOnly: tab === 'saved', inProgress: tab === 'progress', completed: tab === 'done' };
  const list = usePagedList('/courses', filters, { size: 9 });
  const rec = useFetch('/courses/recommended', null, { enabled: tab === 'recommended' });
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  return (
    <>
      <PageHeader title="Skill Development" subtitle="Courses to close skill gaps for the jobs you want." />
      <Tabs value={tab} onChange={setTab} tabs={[
        { value: 'all', label: 'All courses' }, { value: 'recommended', label: 'Recommended' }, { value: 'saved', label: 'Saved' },
        { value: 'progress', label: 'In progress' }, { value: 'done', label: 'Completed' }]} />
      {tab === 'recommended' ? (
        <Async state={rec}>
          {(r) => (
            <>
              {r.missingSkills.length > 0
                ? <div className="mb-3">Skills your best-matching jobs ask for that you do not have yet: {r.missingSkills.map((s) => <span className="badge text-bg-warning me-1" key={s}>{s}</span>)}</div>
                : <div className="alert alert-success">You have no skill gaps for your top matches.</div>}
              {r.courses.length === 0 ? <EmptyState icon="stars" title="No matching courses" text="No course in the catalogue covers your missing skills yet." />
                : <div className="row g-3">{r.courses.map((c) => <div className="col-md-6 col-xl-4" key={c.id}><CourseCard c={c} onChange={rec.reload} /></div>)}</div>}
            </>
          )}
        </Async>
      ) : (
        <>
          <div className="row g-2 mb-3">
            <div className="col-md-4"><SearchInput value={f.q} onChange={set('q')} placeholder="Search courses" /></div>
            <SelectField className="col-md-3 mb-0" value={f.category} placeholder="All categories" options={CATEGORIES} onChange={set('category')} />
            <SelectField className="col-md-3 mb-0" value={f.difficulty} placeholder="All levels" options={LEVELS} onChange={set('difficulty')} />
          </div>
          <Grid list={list} />
        </>
      )}
    </>
  );
}
