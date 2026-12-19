import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ProtectedRoute from '../components/ProtectedRoute';

let auth;
vi.mock('../context/AuthContext', () => ({ useAuth: () => auth }));

const renderAt = (roles) => render(
  <MemoryRouter initialEntries={['/secret']}>
    <Routes>
      <Route element={<ProtectedRoute roles={roles} />}><Route path="/secret" element={<div>secret page</div>} /></Route>
      <Route path="/login" element={<div>login page</div>} />
      <Route path="/student" element={<div>student home</div>} />
    </Routes>
  </MemoryRouter>,
);

describe('ProtectedRoute', () => {
  beforeEach(() => { auth = { user: null, loading: false, hasRole: () => false, homePath: '/login' }; });
  it('redirects anonymous users to login', () => { renderAt(['ADMIN']); expect(screen.getByText('login page')).toBeInTheDocument(); });
  it('sends users without the role to their own home', () => {
    auth = { user: { id: 1 }, loading: false, hasRole: () => false, homePath: '/student' };
    renderAt(['ADMIN']);
    expect(screen.getByText('student home')).toBeInTheDocument();
  });
  it('renders the page for permitted users', () => {
    auth = { user: { id: 1 }, loading: false, hasRole: (...r) => r.includes('ADMIN'), homePath: '/admin' };
    renderAt(['ADMIN']);
    expect(screen.getByText('secret page')).toBeInTheDocument();
  });
});
