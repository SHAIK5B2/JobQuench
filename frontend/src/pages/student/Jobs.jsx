import { useState } from 'react';
import { Async, EmptyState, ErrorState, Loader, PageHeader, Pagination, SearchInput, SelectField } from '../../components/ui';
import useFetch from '../../hooks/useFetch';
import usePagedList from '../../hooks/usePagedList';
import { EMPLOYMENT_TYPES } from '../../utils/transitions';
import { JobRow, Tabs } from './common';

export default function Jobs() {
  const [tab, setTab] = useState('all');
  const [f, setF] = useState({ q: '', employmentType: '', departmentId: '', location: '', eligibleOnly: false });
  const departments = useFetch('/lookups/departments');
  const list = usePagedList('/jobs', { ...f, status: 'OPEN' }, { size: 9, sort: 'applicationDeadline,asc' });
  const recommended = useFetch('/jobs/recommended', { limit: 9 }, { enabled: tab === 'recommended' });
  const set = (k) => (v) => setF((x) => ({ ...x, [k]: v }));

  return (
    <>
      <PageHeader title="Find jobs" subtitle="Open positions, with your eligibility and match score for each." />
      <Tabs value={tab} onChange={setTab} tabs={[{ value: 'all', label: 'All open jobs' }, { value: 'recommended', label: 'Recommended for me' }]} />
      {tab === 'recommended' ? (
        <Async state={recommended}>
          {(jobs) => (jobs.length === 0
            ? <EmptyState icon="stars" title="No recommendations yet" text="Complete your profile and add skills to get recommendations." />
            : <div className="job-list">{jobs.map((j) => <JobRow key={j.id} job={j} />)}</div>)}
        </Async>
      ) : (
        <>
          <div className="filter-bar" role="search" aria-label="Filter jobs">
            <SearchInput value={f.q} onChange={set('q')} placeholder="Search title or description" />
            <input className="form-control" placeholder="Location" aria-label="Location" value={f.location} onChange={(e) => set('location')(e.target.value)} />
            <SelectField className="mb-0" aria-label="Employment type" value={f.employmentType} placeholder="All types" options={EMPLOYMENT_TYPES} onChange={set('employmentType')} />
            <SelectField className="mb-0" aria-label="Department" value={f.departmentId} placeholder="All departments"
              options={(departments.data || []).map((d) => ({ value: d.id, label: d.code }))} onChange={set('departmentId')} />
            <div className="form-check form-switch">
              <input id="elig" type="checkbox" role="switch" className="form-check-input" checked={f.eligibleOnly} onChange={(e) => set('eligibleOnly')(e.target.checked)} />
              <label htmlFor="elig" className="form-check-label">Eligible only</label>
            </div>
          </div>
          {list.loading && !list.data ? <Loader /> : list.error ? <ErrorState message={list.error} onRetry={list.reload} /> : (
            list.data.content.length === 0
              ? <EmptyState icon="briefcase" title="No jobs match your filters" text="Try a different search or clear a filter." />
              : (
                <div className={`viz-frame ${list.loading ? 'is-stale' : ''}`}>
                  <div className="job-list">{list.data.content.map((j) => <JobRow key={j.id} job={j} />)}</div>
                  <Pagination page={list.data.page} totalPages={list.data.totalPages} totalElements={list.data.totalElements} size={list.data.size} onPage={list.setPage} />
                </div>
              )
          )}
        </>
      )}
    </>
  );
}
