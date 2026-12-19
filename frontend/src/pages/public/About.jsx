import usePageTitle from '../../hooks/usePageTitle';
import { STAGES, STAGE_LABEL } from '../../utils/heat';

const STAGE_NOTE = {
  APPLIED: 'The student submits an application with a resume.',
  UNDER_REVIEW: 'The recruiter or placement officer is looking at it.',
  SHORTLISTED: 'The candidate made the shortlist.',
  INTERVIEW_SCHEDULED: 'An interview is booked, with clash detection for the time slot.',
  SELECTED: 'The recruiter has picked the candidate.',
  OFFERED: 'An offer has been made.',
  ACCEPTED: 'The student accepted the offer and counts as placed.',
};

export default function About() {
  usePageTitle('About');
  return (
    <article className="prose-page">
      <h1 className="font-display">About JobQuench</h1>
      <p className="lead">
        JobQuench is a campus placement management system that brings students, recruiters, placement officers, administrators and alumni
        onto one platform.
      </p>

      <h2>What it does</h2>
      <ul>
        <li>Collects student academic profiles, skills, projects and verified documents.</li>
        <li>Lets recruiters register companies, post jobs and manage applicants and interviews, subject to placement-office approval.</li>
        <li>Checks job eligibility with transparent rules (CGPA, department, graduation year, backlogs, skills) and shows a match score.</li>
        <li>Tracks every application through a defined workflow, with notifications by e-mail and in real time.</li>
        <li>Provides placement statistics and exportable reports for the placement cell.</li>
      </ul>

      <h2>How an application moves</h2>
      <p>Every application follows the same path, and each change is recorded with who made it and when.</p>
      <ol className="stage-list">
        {STAGES.map((s) => (
          <li key={s}><b>{STAGE_LABEL[s]}</b><span>{STAGE_NOTE[s]}</span></li>
        ))}
      </ol>
      <p>An application can also end early: a recruiter can reject it, a student can withdraw it or decline an offer.</p>

      <h2>How matching works</h2>
      <p>
        Job recommendations use a rule-based weighted score. The weights are configurable by administrators. The system does not use
        machine learning, and every score can be explained from the student&apos;s own profile.
      </p>

      <h2>Background</h2>
      <p>
        The design follows the published research paper on a web-based campus placement management system from Rajalakshmi Engineering College,
        extended with eligibility rules, analytics, alumni mentorship and administration tools.
      </p>
    </article>
  );
}
