import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import Avatar from '../components/Avatar';

describe('Avatar', () => {
  it('shows initials when the user has no picture', () => {
    render(<Avatar userId={1} name="Shaik Anwar" hasAvatar={false} />);
    expect(screen.getByText('SA')).toBeInTheDocument();
  });
});
