import { Link } from 'react-router-dom';
import { Async, Card, EmptyState, PageHeader } from '../../components/ui';
import useFetch from '../../hooks/useFetch';

export default function SkillGap() {
  const state = useFetch('/insights/skill-gap');
  return (
    <>
      <PageHeader title="Skill gap" subtitle="Skills asked for by open jobs that are not on your profile yet." />
      <Async state={state}>
        {(g) => (
          <Card>
            <p className="mb-3">
              {g.openJobs} open jobs. Your skills alone cover all the listed requirements of <b>{g.jobsFullyCoveredBySkills}</b> of them.
            </p>
            {!g.missingSkills.length ? (
              <EmptyState icon="check-circle" title="No gaps found" text="Your profile covers the skills listed by open jobs." />
            ) : (
              <table className="table align-middle mb-3">
                <thead><tr><th>Skill to learn</th><th className="text-end">Open jobs asking for it</th></tr></thead>
                <tbody>{g.missingSkills.map((m) => <tr key={m.skill}><td>{m.skill}</td><td className="text-end">{m.jobsRequiring}</td></tr>)}</tbody>
              </table>
            )}
            <Link to="/student/courses" className="btn btn-outline-primary me-2">Find courses</Link>
            <Link to="/student/profile/edit" className="btn btn-outline-secondary">Update my skills</Link>
          </Card>
        )}
      </Async>
    </>
  );
}
