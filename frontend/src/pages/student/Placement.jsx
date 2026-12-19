import { Link } from 'react-router-dom';
import { Async, Card, EmptyState, PageHeader, StatusBadge } from '../../components/ui';
import useFetch from '../../hooks/useFetch';
import { fmtDate, fmtLpa } from '../../utils/format';

export default function Placement() {
  const state = useFetch('/placements/my');
  return (
    <>
      <PageHeader title="Placement Status" subtitle="Offers and placement records for your profile." />
      <Async state={state}>
        {(rows) => {
          if (!rows.length) return <EmptyState icon="trophy" title="No offers yet" text="Your offers will be recorded here as you progress." action={<Link to="/student/jobs" className="btn btn-primary">Browse jobs</Link>} />;
          const placed = rows.some((r) => r.status === 'ACCEPTED' || r.status === 'JOINED');
          return (
            <>
              {placed && <div className="alert alert-success"><i className="bi bi-trophy-fill me-2" />Congratulations! You are placed.</div>}
              <div className="row g-3">
                {rows.map((r) => (
                  <div className="col-md-6" key={r.id}>
                    <Card title={r.companyName} actions={<StatusBadge status={r.status} />}>
                      <div className="fw-semibold mb-2">{r.jobRole}</div>
                      <dl className="row mb-0 small">
                        <dt className="col-5">Package</dt><dd className="col-7">{fmtLpa(r.salaryPackage)}</dd>
                        <dt className="col-5">Offer date</dt><dd className="col-7">{fmtDate(r.offerDate)}</dd>
                        <dt className="col-5">Joining date</dt><dd className="col-7">{fmtDate(r.joiningDate)}</dd>
                        {r.remarks && <><dt className="col-5">Remarks</dt><dd className="col-7">{r.remarks}</dd></>}
                      </dl>
                    </Card>
                  </div>
                ))}
              </div>
            </>
          );
        }}
      </Async>
    </>
  );
}
