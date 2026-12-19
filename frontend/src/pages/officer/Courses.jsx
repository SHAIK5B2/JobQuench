import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Card, ConfirmModal, Modal, PageHeader, PagedTable, SearchInput, SelectField, StatusBadge, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import usePagedList from '../../hooks/usePagedList';
import { pretty } from '../../utils/format';

const CATEGORIES = ['JAVA_PROGRAMMING', 'WEB_DEVELOPMENT', 'DATA_SCIENCE', 'CLOUD_COMPUTING', 'DATABASE_MANAGEMENT', 'APTITUDE', 'COMMUNICATION_SKILLS', 'INTERVIEW_PREPARATION'];
const LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'];
const EMPTY = { title: '', description: '', category: 'JAVA_PROGRAMMING', skill: '', courseUrl: '', durationHours: '', difficulty: 'BEGINNER', instructor: '', careerRelevance: '', totalLessons: 5, active: true };

function CourseForm({ course, onClose, onSaved }) {
  const toast = useToast();
  const [f, setF] = useState(course ? {
    title: course.title, description: course.description || '', category: course.category, skill: course.skill || '', courseUrl: course.courseUrl || '',
    durationHours: course.durationHours ?? '', difficulty: course.difficulty, instructor: course.instructor || '', careerRelevance: course.careerRelevance || '',
    totalLessons: course.totalLessons, active: course.active,
  } : EMPTY);
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    const err = {};
    if (!f.title.trim()) err.title = 'Title is required';
    if (f.courseUrl && !/^https?:\/\/\S+$/.test(f.courseUrl)) err.courseUrl = 'Must be a valid http(s) URL';
    if (f.durationHours !== '' && (f.durationHours < 1 || f.durationHours > 2000)) err.durationHours = 'Between 1 and 2000 hours';
    if (!f.totalLessons || f.totalLessons < 1 || f.totalLessons > 200) err.totalLessons = 'Between 1 and 200 lessons';
    setErrors(err);
    if (Object.keys(err).length) return;
    setBusy(true);
    const body = {
      title: f.title.trim(), description: f.description.trim() || null, category: f.category, skill: f.skill.trim() || null,
      courseUrl: f.courseUrl.trim() || null, durationHours: f.durationHours === '' ? null : Number(f.durationHours), difficulty: f.difficulty,
      instructor: f.instructor.trim() || null, careerRelevance: f.careerRelevance.trim() || null, totalLessons: Number(f.totalLessons), active: f.active,
    };
    try {
      if (course) await api.put(`/courses/${course.id}`, body); else await api.post('/courses', body);
      toast.success(course ? 'Course updated' : 'Course created');
      onSaved();
    } catch (ex) {
      setErrors(fieldErrors(ex));
      toast.error(errorMessage(ex));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal show title={course ? 'Edit course' : 'Add course'} onClose={onClose} size="lg">
      <form onSubmit={submit}>
        <TextField label="Title" required value={f.title} error={errors.title} onChange={set('title')} />
        <TextArea label="Description" value={f.description} error={errors.description} onChange={set('description')} />
        <div className="row">
          <SelectField className="col-md-6" label="Category" required value={f.category} options={CATEGORIES} onChange={set('category')} />
          <SelectField className="col-md-6" label="Difficulty" required value={f.difficulty} options={LEVELS} onChange={set('difficulty')} />
          <TextField className="col-md-6" label="Skill taught" value={f.skill} help="Used to recommend this course for missing skills" onChange={set('skill')} />
          <TextField className="col-md-6" label="Instructor" value={f.instructor} onChange={set('instructor')} />
          <TextField className="col-md-6" label="Course URL" value={f.courseUrl} error={errors.courseUrl} onChange={set('courseUrl')} />
          <TextField className="col-md-3" label="Duration (hours)" type="number" value={f.durationHours} error={errors.durationHours} onChange={set('durationHours')} />
          <TextField className="col-md-3" label="Lessons" type="number" required value={f.totalLessons} error={errors.totalLessons} onChange={set('totalLessons')} />
        </div>
        <TextField label="Career relevance" value={f.careerRelevance} onChange={set('careerRelevance')} />
        <div className="form-check mb-3">
          <input id="active" type="checkbox" className="form-check-input" checked={f.active} onChange={(e) => set('active')(e.target.checked)} />
          <label htmlFor="active" className="form-check-label">Active (visible to students)</label>
        </div>
        <div className="text-end"><SubmitButton busy={busy}>{course ? 'Save changes' : 'Create course'}</SubmitButton></div>
      </form>
    </Modal>
  );
}

export default function OfficerCourses() {
  const toast = useToast();
  const [filters, setFilters] = useState({ q: '', category: '', difficulty: '' });
  const list = usePagedList('/courses', filters, { size: 10, sort: 'title,asc' });
  const [form, setForm] = useState(null); // null | {} | course
  const [del, setDel] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setFilters((f) => ({ ...f, [k]: v }));

  const toggle = async (c) => {
    try {
      await api.put(`/courses/${c.id}`, {
        title: c.title, description: c.description, category: c.category, skill: c.skill, courseUrl: c.courseUrl, durationHours: c.durationHours,
        difficulty: c.difficulty, instructor: c.instructor, careerRelevance: c.careerRelevance, totalLessons: c.totalLessons, active: !c.active,
      });
      toast.success(c.active ? 'Course deactivated' : 'Course activated');
      list.reload();
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  const remove = async () => {
    setBusy(true);
    try {
      await api.delete(`/courses/${del.id}`);
      toast.success('Course removed (courses with student activity are deactivated instead)');
      setDel(null);
      list.reload();
    } catch (e) {
      toast.error(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <PageHeader title="Manage Courses" subtitle="Skill development courses shown to students." actions={<button className="btn btn-primary" onClick={() => setForm({})}><i className="bi bi-plus-lg me-1" />Add course</button>} />
      <Card>
        <div className="row g-2 mb-3">
          <div className="col-md-4"><SearchInput value={filters.q} onChange={set('q')} placeholder="Search courses" /></div>
          <div className="col-md-4">
            <select className="form-select" value={filters.category} onChange={(e) => set('category')(e.target.value)} aria-label="Category">
              <option value="">All categories</option>{CATEGORIES.map((c) => <option key={c} value={c}>{pretty(c)}</option>)}
            </select>
          </div>
          <div className="col-md-4">
            <select className="form-select" value={filters.difficulty} onChange={(e) => set('difficulty')(e.target.value)} aria-label="Difficulty">
              <option value="">All levels</option>{LEVELS.map((c) => <option key={c} value={c}>{pretty(c)}</option>)}
            </select>
          </div>
        </div>
        <PagedTable
          list={list}
          emptyTitle="No courses found"
          columns={[
            { key: 'title', label: 'Title', sortKey: 'title' },
            { key: 'category', label: 'Category', sortKey: 'category', render: (r) => pretty(r.category) },
            { key: 'skill', label: 'Skill' },
            { key: 'difficulty', label: 'Level', sortKey: 'difficulty', render: (r) => pretty(r.difficulty) },
            { key: 'durationHours', label: 'Hours' },
            { key: 'totalLessons', label: 'Lessons' },
            { key: 'active', label: 'Status', render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} /> },
            {
              key: 'a', label: '', className: 'text-nowrap',
              render: (r) => (
                <>
                  <button className="btn btn-sm btn-outline-primary me-1" title="Edit" onClick={() => setForm(r)}><i className="bi bi-pencil" /></button>
                  <button className="btn btn-sm btn-outline-secondary me-1" title={r.active ? 'Deactivate' : 'Activate'} onClick={() => toggle(r)}><i className={`bi bi-toggle-${r.active ? 'on' : 'off'}`} /></button>
                  <button className="btn btn-sm btn-outline-danger" title="Delete" onClick={() => setDel(r)}><i className="bi bi-trash" /></button>
                </>
              ),
            },
          ]}
        />
      </Card>
      {form && <CourseForm course={form.id ? form : null} onClose={() => setForm(null)} onSaved={() => { setForm(null); list.reload(); }} />}
      <ConfirmModal show={!!del} danger busy={busy} title="Remove course" message={`Remove "${del?.title}"? If students have saved or started it, it is deactivated instead of deleted.`} confirmText="Remove" onConfirm={remove} onCancel={() => setDel(null)} />
    </>
  );
}
