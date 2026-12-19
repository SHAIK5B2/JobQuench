import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import api, { getToken, setToken } from '../api/client';
import { ROLE_HOME } from '../utils/format';

const AuthContext = createContext(null);

const ROLE_PRIORITY = ['ADMIN', 'PLACEMENT_OFFICER', 'RECRUITER', 'STUDENT', 'ALUMNI'];

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(!!getToken());

  const clear = useCallback(() => { setToken(null); setUser(null); }, []);

  useEffect(() => {
    if (!getToken()) return;
    api.get('/auth/me').then((r) => setUser(r.data)).catch(clear).finally(() => setLoading(false));
  }, [clear]);

  useEffect(() => {
    const handler = () => clear();
    window.addEventListener('jq:unauthorized', handler);
    return () => window.removeEventListener('jq:unauthorized', handler);
  }, [clear]);

  const login = useCallback(async (email, password, role) => {
    const { data } = await api.post('/auth/login', { email, password, role: role || null });
    setToken(data.token);
    setUser(data.user);
    return data.user;
  }, []);

  const loginGoogle = useCallback(async (credential) => {
    const { data } = await api.post('/auth/google', { credential });
    setToken(data.token);
    setUser(data.user);
    return data.user;
  }, []);

  const logout = useCallback(async () => {
    try { await api.post('/auth/logout'); } catch { /* token may already be invalid */ }
    clear();
  }, [clear]);

  const refresh = useCallback(async () => {
    const { data } = await api.get('/auth/me');
    setUser(data);
    return data;
  }, []);

  const value = useMemo(() => {
    const roles = user?.roles || [];
    const primaryRole = ROLE_PRIORITY.find((r) => roles.includes(r)) || null;
    return {
      user, loading, login, loginGoogle, logout, refresh,
      roles, primaryRole,
      homePath: primaryRole ? ROLE_HOME[primaryRole] : '/login',
      hasRole: (...rs) => rs.some((r) => roles.includes(r)),
    };
  }, [user, loading, login, loginGoogle, logout, refresh]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
