import { useState } from 'react';
import { Card, PageHeader, PagedTable, SearchInput } from '../../components/ui';
import usePagedList from '../../hooks/usePagedList';
import { fmtDateTime } from '../../utils/format';

export default function OfficerFeedback() {
  const [filters, setFilters] = useState({ category: '' });
  const list = usePagedList('/feedback', filters, { size: 10 });
  return (
    <>
      <PageHeader title="User Feedback" subtitle="Feedback submitted by students, recruiters and alumni." />
      <Card>
        <div className="mb-3"><SearchInput value={filters.category} onChange={(v) => setFilters({ category: v })} placeholder="Filter by exact category (e.g. General)" /></div>
        <PagedTable
          list={list}
          emptyTitle="No feedback yet"
          columns={[
            { key: 'createdAt', label: 'Date', render: (r) => fmtDateTime(r.createdAt) },
            { key: 'userName', label: 'From', render: (r) => <><div>{r.userName}</div><div className="small text-muted">{r.userEmail}</div></> },
            { key: 'category', label: 'Category' },
            { key: 'subject', label: 'Subject' },
            { key: 'message', label: 'Message', render: (r) => <span style={{ whiteSpace: 'pre-wrap' }}>{r.message}</span> },
            { key: 'rating', label: 'Rating', render: (r) => (r.rating ? `${r.rating} / 5` : '-') },
          ]}
        />
      </Card>
    </>
  );
}
