import { useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import QuenchCurve from '../../components/QuenchCurve';
import usePageTitle from '../../hooks/usePageTitle';

const ROLES = [
  {
    key: 'students', icon: 'mortarboard', name: 'Students',
    title: 'Find the right jobs, and know why',
    lead: 'Every job shows whether you are eligible and how well your profile matches, with the exact skills you are missing.',
    points: [
      'See an eligibility checklist and a match score for each job.',
      'Apply with a resume and follow the application from applied to accepted.',
      'Get interview slots without clashes, and reminders by e-mail.',
      'Ask alumni for mentorship and read their interview experiences.',
    ],
    cta: { to: '/register', label: 'Create a student account' },
  },
  {
    key: 'recruiters', icon: 'building', name: 'Recruiters',
    title: 'Post jobs and manage applicants in one place',
    lead: 'Register your company, publish roles once the placement office approves them, and move candidates through your process.',
    points: [
      'The placement office verifies new companies before jobs go live.',
      'Review applicants against your requirements, then shortlist or reject.',
      'Schedule interviews and record results.',
      'See where candidates are in your hiring funnel.',
    ],
    cta: { to: '/register', label: 'Create a recruiter account' },
  },
  {
    key: 'officers', icon: 'clipboard-data', name: 'Placement officers',
    title: 'Run the placement cell without spreadsheets',
    lead: 'One queue shows what needs a decision, and every number on the dashboard comes straight from the records.',
    points: [
      'Approve companies and jobs, and schedule placement drives.',
      'Verify student documents and moderate company reviews.',
      'Track placements by department and company.',
      'Export reports as CSV, Excel or PDF.',
    ],
    note: 'Placement officer accounts are created by the administrator.',
  },
  {
    key: 'admins', icon: 'shield-check', name: 'Administrators',
    title: 'Keep the system accountable',
    lead: 'Set up the campus once, then let the placement cell run on it.',
    points: [
      'Manage users, roles, departments and academic years.',
      'Tune the job-match weights and system settings.',
      'Review the audit log of who changed what.',
      'Create database backups.',
    ],
    note: 'The first administrator account is created when the system starts.',
  },
  {
    key: 'alumni', icon: 'people', name: 'Alumni',
    title: 'Help the campus you came from',
    lead: 'Pass on openings and advice to students who are where you were.',
    points: [
      'Share job opportunities and referrals.',
      'Answer mentorship requests when you have time.',
      'Chat with students and review companies you know.',
    ],
    cta: { to: '/register', label: 'Create an alumni account' },
  },
];

const FEATURES = [
  ['person-badge', 'Student profiles', 'Academic details, skills, projects and verified documents in one place.'],
  ['bullseye', 'Matching you can explain', 'CGPA, department, graduation year, backlogs and skills are each checked and shown. No black box.'],
  ['send-check', 'Application tracking', 'Every status change is recorded, and the student hears about it by e-mail and in the app straight away.'],
  ['calendar-event', 'Drives and interviews', 'Schedule drives and interviews with clash detection and reminders.'],
  ['people', 'Alumni network', 'A directory of graduates, mentorship requests and real interview experiences.'],
  ['bar-chart-line', 'Reports and analytics', 'Placement statistics by department and company, exportable as CSV, Excel and PDF.'],
];

function Roles() {
  const [active, setActive] = useState(0);
  const tabs = useRef([]);
  const role = ROLES[active];

  const onKeyDown = (e) => {
    const n = ROLES.length;
    let next = null;
    if (e.key === 'ArrowDown' || e.key === 'ArrowRight') next = (active + 1) % n;
    else if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') next = (active - 1 + n) % n;
    else if (e.key === 'Home') next = 0;
    else if (e.key === 'End') next = n - 1;
    if (next === null) return;
    e.preventDefault();
    setActive(next);
    tabs.current[next]?.focus();
  };

  return (
    <div className="roles">
      <div className="role-tabs" role="tablist" aria-label="Roles" onKeyDown={onKeyDown}>
        {ROLES.map((r, i) => (
          <button key={r.key} type="button" role="tab" ref={(el) => { tabs.current[i] = el; }} id={`role-tab-${r.key}`} className="role-tab"
            aria-selected={i === active} aria-controls="role-panel" tabIndex={i === active ? 0 : -1} onClick={() => setActive(i)}>
            <i className={`bi bi-${r.icon}`} aria-hidden="true" />{r.name}
          </button>
        ))}
      </div>
      <div className="role-panel" role="tabpanel" id="role-panel" aria-labelledby={`role-tab-${role.key}`} tabIndex={0}>
        <h3>{role.title}</h3>
        <p className="lead-sm">{role.lead}</p>
        <ul className="role-points">
          {role.points.map((p) => <li key={p}><i className="bi bi-check2-circle" aria-hidden="true" /><span>{p}</span></li>)}
        </ul>
        {role.cta
          ? <Link to={role.cta.to} className="btn btn-primary">{role.cta.label}</Link>
          : <p className="small text-muted mb-0">{role.note} <Link to="/login">Sign in</Link></p>}
      </div>
    </div>
  );
}

export default function Home() {
  usePageTitle();
  return (
    <>
      <section className="hero" aria-labelledby="hero-title">
        <div className="hero-glow" aria-hidden="true" />
        <div className="pub-wrap">
          <div className="hero-grid">
            <div>
              <h1 className="hero-title" id="hero-title">Follow every application from applied to accepted</h1>
              <p className="hero-lead">
                JobQuench gives students, recruiters, placement officers and alumni one place to build profiles, check eligibility,
                run interviews and report on results.
              </p>
              <div className="hero-cta">
                <Link to="/register" className="btn-hero">Create an account</Link>
                <Link to="/login" className="btn-hero-ghost">Sign in</Link>
              </div>
              <p className="hero-note">Job matching follows clear rules you can inspect. It does not use machine learning.</p>
            </div>
            <div className="hero-visual">
              <QuenchCurve caption="The seven stages every application passes through." />
            </div>
          </div>
        </div>
      </section>

      <section className="pub-section alt" aria-labelledby="roles-title">
        <div className="pub-wrap">
          <h2 className="section-title" id="roles-title">A workspace for each role</h2>
          <p className="section-lead">Everyone signs in to the same system and sees only what their role needs.</p>
          <Roles />
        </div>
      </section>

      <section className="pub-section" aria-labelledby="features-title">
        <div className="pub-wrap">
          <h2 className="section-title" id="features-title">One record for the whole placement season</h2>
          <p className="section-lead">Profiles, eligibility, applications, interviews, alumni and reports share the same data, so nothing is typed in twice.</p>
          <div className="ledger">
            {FEATURES.map(([icon, title, text]) => (
              <div className="ledger-item" key={title}>
                <div className="feature-icon"><i className={`bi bi-${icon}`} aria-hidden="true" /></div>
                <div>
                  <h3>{title}</h3>
                  <p>{text}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="closing" aria-labelledby="closing-title">
        <div className="pub-wrap wrap">
          <div>
            <h2 id="closing-title" className="font-display">Bring your placement season into one place</h2>
            <p>Students, recruiters and alumni can register in a minute. Placement officers and administrators receive their accounts from the administrator.</p>
          </div>
          <div className="hero-cta">
            <Link to="/register" className="btn-hero">Create an account</Link>
            <Link to="/login" className="btn-hero-ghost">Sign in</Link>
          </div>
        </div>
      </section>
    </>
  );
}
