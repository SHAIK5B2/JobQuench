import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../../api/client';
import { Async, Card, EmptyState, PageHeader, SelectField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

const tone = (pct) => (pct >= 75 ? 'success' : pct >= 45 ? 'warning' : 'danger');

export default function ResumeAnalyzer() {
  const toast = useToast();
  const me = useFetch('/students/me');
  const resumes = useFetch(me.data ? `/students/${me.data.id}/resumes` : null, null, { enabled: !!me.data });
  const jobs = useFetch('/jobs', { size: 100, status: 'OPEN' });
  const [resumeId, setResumeId] = useState('');
  const [jobId, setJobId] = useState('');
  const [ai, setAi] = useState(false);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null);

  const run = async (e) => {
    e.preventDefault();
    if (!resumeId) { toast.error('Choose a resume to analyze.'); return; }
    setBusy(true);
    setResult(null);
    try {
      const { data } = await api.post(`/resumes/${resumeId}/analyze`, { jobId: jobId ? Number(jobId) : null, includeAiFeedback: ai }, { timeout: 90000 });
      setResult(data);
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Resume Analyzer" subtitle="Check your PDF resume against clear rules, and optionally against a job." />
      <Async state={resumes}>
        {(list) => (list.length === 0 ? (
          <EmptyState icon="file-earmark-person" title="No resume uploaded yet" text="Upload a PDF resume first." action={<Link className="btn btn-primary" to="/student/resumes">Upload resume</Link>} />
        ) : (
          <div className="row g-4">
            <div className="col-lg-4">
              <Card title="Analyze">
                <form onSubmit={run}>
                  <SelectField label="Resume" required value={resumeId} placeholder="Select a resume" options={list.map((r) => ({ value: r.id, label: `${r.originalName}${r.active ? ' (active)' : ''}` }))} onChange={setResumeId} />
                  <SelectField label="Compare with a job (optional)" value={jobId} placeholder="No specific job" options={(jobs.data?.content || []).map((j) => ({ value: j.id, label: `${j.title} - ${j.companyName}` }))} onChange={setJobId} />
                  <div className="form-check mb-3">
                    <input id="ai" type="checkbox" className="form-check-input" checked={ai} onChange={(e) => setAi(e.target.checked)} />
                    <label htmlFor="ai" className="form-check-label">Also get written AI feedback</label>
                    <div className="form-text">Sends the text of your resume (e-mail and phone removed) to the AI provider. Available only if the administrator has enabled AI.</div>
                  </div>
                  <button className="btn btn-primary w-100" disabled={busy}>{busy ? <><span className="spinner-border spinner-border-sm me-2" />Analyzing…</> : 'Analyze resume'}</button>
                </form>
                <p className="small text-muted mt-3 mb-0">The score uses fixed rules (contact details, sections, length, action verbs, measurable results, skills, structure). It is a guide, not a prediction of hiring decisions, and it is not machine learning.</p>
              </Card>
            </div>
            <div className="col-lg-8">
              {!result && !busy && <EmptyState icon="clipboard-data" title="No analysis yet" text="Choose a resume and press Analyze." />}
              {result && (
                <>
                  <Card className="mb-3">
                    <div className="d-flex align-items-center gap-4 flex-wrap">
                      <div className={`display-4 fw-bold text-${tone(result.overallScore)}`}>{result.overallScore}<span className="fs-5 text-muted">/100</span></div>
                      <div><div className="fw-semibold">{result.rating}</div><div className="small text-muted">{result.fileName} · {result.pages} page(s) · {result.wordCount} words</div><div className="small text-muted">{result.method}</div></div>
                    </div>
                  </Card>
                  <Card title="Score breakdown" className="mb-3">
                    {result.checks.map((c) => {
                      const pct = Math.round((100 * c.score) / c.max);
                      return (
                        <div className="mb-3" key={c.name}>
                          <div className="d-flex justify-content-between"><span className="fw-medium">{c.name}</span><span>{c.score}/{c.max}</span></div>
                          <div className="progress" style={{ height: 8 }}><div className={`progress-bar bg-${tone(pct)}`} style={{ width: `${pct}%` }} role="progressbar" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100} /></div>
                          <div className="small text-muted">{c.detail}</div>
                        </div>
                      );
                    })}
                  </Card>
                  {result.jobMatch && (
                    <Card title={`Match with ${result.jobMatch.jobTitle}`} className="mb-3">
                      <div className={`fs-4 fw-bold text-${tone(result.jobMatch.percent)}`}>{result.jobMatch.percent}% of required skills found</div>
                      <div className="mt-2">{result.jobMatch.matchedSkills.map((s) => <span key={s} className="badge text-bg-success me-1">{s}</span>)}{result.jobMatch.missingSkills.map((s) => <span key={s} className="badge text-bg-secondary me-1">Missing: {s}</span>)}</div>
                    </Card>
                  )}
                  <div className="row g-3 mb-3">
                    <div className="col-md-6"><Card title="Sections"><div>{result.sectionsFound.map((s) => <div key={s} className="text-success"><i className="bi bi-check-circle me-1" />{s}</div>)}{result.sectionsMissing.map((s) => <div key={s} className="text-danger"><i className="bi bi-x-circle me-1" />{s}</div>)}</div></Card></div>
                    <div className="col-md-6"><Card title="Skills found">{result.detectedSkills.length ? result.detectedSkills.map((s) => <span key={s} className="badge text-bg-light border me-1">{s}</span>) : <span className="text-muted">None recognised from the skill catalogue.</span>}</Card></div>
                  </div>
                  <Card title="How to improve" className="mb-3">
                    {result.suggestions.length ? <ul className="mb-0">{result.suggestions.map((s, i) => <li key={i}>{s}</li>)}</ul> : <span className="text-success">No rule-based issues found. Nice work.</span>}
                  </Card>
                  {ai && !result.aiFeedback && <div className="alert alert-warning">AI feedback was not produced: {result.aiNote || 'AI is not enabled on this server.'}</div>}
                  {result.aiFeedback && <Card title="AI feedback"><div style={{ whiteSpace: 'pre-wrap' }}>{result.aiFeedback}</div><div className="small text-muted mt-2">Generated by an AI model. Check it before relying on it.</div></Card>}
                </>
              )}
            </div>
          </div>
        ))}
      </Async>
    </>
  );
}
