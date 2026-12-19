import { Link } from 'react-router-dom';
import { Chip, Meter, Pill, StatusBadge } from '../../components/ui';
import { fmtLpa, initials, pretty } from '../../utils/format';

/** Match score as a pill: eligibility is the status, the percentage is the figure. */
export function MatchBadge({ match }) {
  if (!match) return null;
  if (!match.eligible) return <Pill tone="bad">Not eligible</Pill>;
  const tone = match.matchPercentage >= 75 ? 'good' : match.matchPercentage >= 50 ? 'wait' : 'idle';
  return <Pill tone={tone}>{match.matchPercentage}% match</Pill>;
}

/** Large percentage with a single-hue meter. Ineligible jobs keep the figure but lose the colour and say why. */
export function MatchMeter({ match }) {
  if (!match) return null;
  const pct = Number(match.matchPercentage) || 0;
  return (
    <div className={`match${match.eligible ? '' : ' is-blocked'}`}>
      <span className="num">{pct}%</span>
      <span className="cap">{match.eligible ? 'match' : <><i className="bi bi-slash-circle" aria-hidden="true" /> not eligible</>}</span>
      <Meter value={pct} tone={match.eligible ? undefined : 'idle'} label="Match score" />
    </div>
  );
}

/** One job in a list. The whole row opens the job; the title link carries the focus ring and the accessible name. */
export function JobRow({ job }) {
  const skills = job.requiredSkills || [];
  return (
    <article className="job-row">
      <div className="mono" aria-hidden="true">{initials(job.companyName)}</div>
      <div className="min-w-0">
        <h3 className="job-title">
          <Link to={`/student/jobs/${job.id}`}>{job.title}</Link>
          {job.applied && <StatusBadge status={job.applicationStatus} />}
        </h3>
        <p className="job-meta">{job.companyName}{job.location ? `, ${job.location}` : ''}</p>
        <div className="chip-row">
          <Chip>{pretty(job.employmentType)}</Chip>
          {job.salaryPackage != null && <Chip icon="cash-stack">{fmtLpa(job.salaryPackage)}</Chip>}
          {job.minCgpa != null && <Chip>Min CGPA {job.minCgpa}</Chip>}
          {skills.slice(0, 4).map((s) => <Chip skill key={s}>{s}</Chip>)}
          {skills.length > 4 && <Chip>+{skills.length - 4} more</Chip>}
        </div>
      </div>
      <MatchMeter match={job.match} />
    </article>
  );
}
export const JobCard = JobRow;

const METER_TONE = { success: 'good', danger: 'bad', warning: 'wait', secondary: 'idle' };

/** A ratio against 100. `color` keeps the old Bootstrap names (success, danger, warning) and maps them to the status tones. */
export function Progress({ value, color }) {
  return <Meter value={value} tone={METER_TONE[color]} />;
}

export function Tabs({ tabs, value, onChange }) {
  return (
    <ul className="nav nav-tabs mb-3" role="tablist">
      {tabs.map((t) => (
        <li className="nav-item" key={t.value} role="presentation">
          <button type="button" role="tab" aria-selected={value === t.value} className={`nav-link ${value === t.value ? 'active' : ''}`} onClick={() => onChange(t.value)}>{t.label}</button>
        </li>
      ))}
    </ul>
  );
}
