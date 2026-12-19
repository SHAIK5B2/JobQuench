import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { DataTable, Pagination, StatusBadge } from '../components/ui';

describe('DataTable', () => {
  const columns = [{ key: 'name', label: 'Name', sortKey: 'name' }, { key: 'age', label: 'Age' }];
  it('renders rows', () => {
    render(<DataTable columns={columns} rows={[{ id: 1, name: 'Asha', age: 21 }]} />);
    expect(screen.getByText('Asha')).toBeInTheDocument();
    expect(screen.getByText('21')).toBeInTheDocument();
  });
  it('shows an empty state with no rows', () => {
    render(<DataTable columns={columns} rows={[]} emptyTitle="Nothing to show" />);
    expect(screen.getByText('Nothing to show')).toBeInTheDocument();
  });
  it('calls onSort for sortable headers', () => {
    const onSort = vi.fn();
    render(<DataTable columns={columns} rows={[{ id: 1, name: 'A', age: 1 }]} onSort={onSort} />);
    fireEvent.click(screen.getByText('Name'));
    expect(onSort).toHaveBeenCalledWith('name');
  });
});

describe('StatusBadge', () => {
  it('prettifies the status', () => { render(<StatusBadge status="UNDER_REVIEW" />); expect(screen.getByText('Under Review')).toBeInTheDocument(); });
});

describe('Pagination', () => {
  it('renders without crashing for multiple pages', () => {
    const { container } = render(<Pagination page={0} totalPages={3} totalElements={25} size={10} onPage={() => {}} onSize={() => {}} />);
    expect(container.textContent).toMatch(/25/);
  });
});
