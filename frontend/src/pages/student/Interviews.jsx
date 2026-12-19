import { downloadFile } from '../../api/client';
import { Async, Card, EmptyState, PageHeader, StatusBadge } from '../../components/ui';
import useFetch from '../../hooks/useFetch';
import { fmtDate, fmtTime } from '../../utils/format';

export default function Interviews() {
  const state = useFetch('/interviews/my');
  return (
    <>
      <PageHeader title="Interview Schedule" subtitle="Your upcoming and past interview rounds."
        actions={<button className="btn btn-outline-primary" onClick={() => downloadFile('/interviews/my.ics', {}, 'jobquench-interviews.ics')}><i className="bi bi-calendar-plus me-1" />Add to calendar</button>} />
      <Async state={state}>
        {(rows) => {
          if (!rows.length) return <EmptyState icon="camera-video-off" title="No interviews scheduled" text="Interviews appear here once a recruiter schedules them." />;
          const byDate = rows.reduce((acc, i) => { (acc[i.interviewDate] = acc[i.interviewDate] || []).push(i); return acc; }, {});
          const dates = Object.keys(byDate).sort();
          const today = new Date().toISOString().slice(0, 10);
          return dates.map((d) => (
            <Card key={d} title={<>{fmtDate(d)} {d === today && <span className="badge text-bg-primary ms-2">Today</span>}</>} className="mb-3">
              {byDate[d].map((i) => (
                <div key={i.id} className="d-flex flex-wrap justify-content-between align-items-start border-bottom py-2">
                  <div>
                    <div className="fw-semibold">{i.companyName} - {i.roundName}</div>
                    <div className="small text-muted">{i.jobTitle} &middot; {fmtTime(i.startTime)} - {fmtTime(i.endTime)}</div>
                    {i.location && <div className="small"><i className="bi bi-geo-alt me-1" />{i.location}</div>}
                    {i.meetingLink && <div className="small"><i className="bi bi-link-45deg me-1" /><a href={i.meetingLink} target="_blank" rel="noreferrer noopener">Join meeting</a></div>}
                    {i.interviewer && <div className="small text-muted">Interviewer: {i.interviewer}</div>}
                    {i.feedback && <div className="small mt-1">Feedback: {i.feedback}</div>}
                  </div>
                  <div className="text-end"><StatusBadge status={i.status} />{i.result && i.result !== 'PENDING' && <div className="mt-1"><StatusBadge status={i.result} /></div>}</div>
                </div>
              ))}
            </Card>
          ));
        }}
      </Async>
    </>
  );
}
