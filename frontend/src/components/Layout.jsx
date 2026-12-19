import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import api, { errorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import usePageTitle from '../hooks/usePageTitle';
import { connectSocket } from '../utils/socket';
import { NAV, navGroups } from '../utils/nav';
import { ROLE_HOME, ROLE_LABEL, fmtRelative } from '../utils/format';
import { notifyChanged, resolveLink } from '../utils/notify';
import { useTheme } from '../utils/theme';
import Avatar, { bumpAvatars } from './Avatar';
import AiAssistant from './AiAssistant';
import BrandMark from './BrandMark';
import { Modal, SubmitButton, TextField } from './ui';

const ROLE_ICON = { STUDENT: 'mortarboard', RECRUITER: 'briefcase', PLACEMENT_OFFICER: 'clipboard-check', ADMIN: 'shield-check', ALUMNI: 'people' };
const IS_MAC = typeof navigator !== 'undefined' && /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent || '');

function ChangePasswordModal({ show, onClose }) {
  const toast = useToast();
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirm: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.newPassword !== form.confirm) { setError('The new passwords do not match.'); return; }
    setBusy(true);
    try {
      await api.post('/auth/change-password', { currentPassword: form.currentPassword, newPassword: form.newPassword });
      toast.success('Password changed');
      setForm({ currentPassword: '', newPassword: '', confirm: '' });
      onClose();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal show={show} title="Change password" onClose={onClose}>
      <form onSubmit={submit}>
        {error && <div className="alert alert-danger py-2">{error}</div>}
        <TextField label="Current password" type="password" required value={form.currentPassword} autoComplete="current-password"
          onChange={(v) => setForm({ ...form, currentPassword: v })} />
        <TextField label="New password" type="password" required value={form.newPassword} autoComplete="new-password"
          help="At least 8 characters with a letter and a digit" onChange={(v) => setForm({ ...form, newPassword: v })} />
        <TextField label="Confirm new password" type="password" required value={form.confirm} autoComplete="new-password"
          onChange={(v) => setForm({ ...form, confirm: v })} />
        <div className="text-end"><SubmitButton busy={busy}>Update password</SubmitButton></div>
      </form>
    </Modal>
  );
}

function AccountModal({ show, onClose }) {
  const toast = useToast();
  const { user, refresh } = useAuth();
  const fileRef = useRef(null);
  const [busy, setBusy] = useState(false);

  const upload = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!/\.(png|jpe?g)$/i.test(file.name)) { toast.error('Choose a PNG or JPG image.'); return; }
    if (file.size > 5 * 1024 * 1024) { toast.error('The picture must be smaller than 5 MB.'); return; }
    const fd = new FormData();
    fd.append('file', file);
    setBusy(true);
    try { await api.post('/account/avatar', fd); await refresh(); bumpAvatars(); toast.success('Profile picture updated'); } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const remove = async () => {
    setBusy(true);
    try { await api.delete('/account/avatar'); await refresh(); bumpAvatars(); toast.success('Profile picture removed'); } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  const toggleMail = async (checked) => {
    try { await api.put('/account/preferences', { emailNotifications: checked }); await refresh(); toast.success(checked ? 'E-mail notifications on' : 'E-mail notifications off'); } catch (err) { toast.error(errorMessage(err)); }
  };

  return (
    <Modal show={show} title="My account" onClose={onClose}>
      <div className="d-flex align-items-center gap-3 mb-3">
        <Avatar userId={user?.id} name={user?.fullName} hasAvatar={user?.hasAvatar} size={80} className="avatar-light" />
        <div>
          <div className="fw-semibold">{user?.fullName}</div>
          <div className="small text-muted mb-2">{user?.email}</div>
          <input ref={fileRef} type="file" accept=".png,.jpg,.jpeg" hidden onChange={upload} />
          <div className="btn-group btn-group-sm">
            <button className="btn btn-outline-primary" disabled={busy} onClick={() => fileRef.current.click()}>{user?.hasAvatar ? 'Change picture' : 'Upload picture'}</button>
            {user?.hasAvatar && <button className="btn btn-outline-danger" disabled={busy} onClick={remove}>Remove</button>}
          </div>
          <div className="form-text">PNG or JPG, up to 5 MB.</div>
        </div>
      </div>
      <hr />
      <div className="form-check form-switch">
        <input id="mail-pref" type="checkbox" role="switch" className="form-check-input" checked={user?.emailNotifications ?? true} onChange={(e) => toggleMail(e.target.checked)} />
        <label htmlFor="mail-pref" className="form-check-label">E-mail me when I get a notification</label>
      </div>
      <div className="form-text">Applies to job, application, interview, drive, document and announcement alerts. Account e-mails such as password reset are always sent. Notifications still appear in the app.</div>
    </Modal>
  );
}

/** Closes a popover on an outside press or Escape. `onClose(true)` means "give focus back to the button that opened it". */
function useDismiss(ref, active, onClose) {
  useEffect(() => {
    if (!active) return undefined;
    const onDown = (e) => { if (ref.current && !ref.current.contains(e.target)) onClose(false); };
    const onKey = (e) => { if (e.key === 'Escape') onClose(true); };
    document.addEventListener('mousedown', onDown);
    document.addEventListener('keydown', onKey);
    return () => { document.removeEventListener('mousedown', onDown); document.removeEventListener('keydown', onKey); };
  }, [ref, active, onClose]);
}

/** The latest notifications, opened from the bell. Stays current while open (live socket events and read/delete elsewhere). */
function NotificationPanel({ home, unread, onClose }) {
  const navigate = useNavigate();
  const [rows, setRows] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    api.get('/notifications', { params: { page: 0, size: 8 } })
      .then((r) => { setRows(r.data.content || []); setError(''); })
      .catch((e) => setError(errorMessage(e)));
  }, []);

  useEffect(() => {
    load();
    window.addEventListener('jq:notification', load);
    window.addEventListener('jq:notifications-changed', load);
    return () => { window.removeEventListener('jq:notification', load); window.removeEventListener('jq:notifications-changed', load); };
  }, [load]);

  const open = async (n) => {
    const target = resolveLink(n.link, home);
    if (!n.read) {
      try { await api.put(`/notifications/${n.id}/read`); notifyChanged(); } catch { /* the link still opens */ }
    }
    onClose(false);
    if (target) navigate(target);
  };
  const markAll = async () => {
    try { await api.put('/notifications/read-all'); notifyChanged(); } catch (e) { setError(errorMessage(e)); }
  };

  return (
    <div className="pop pop-down notif-pop" role="dialog" aria-label="Notifications">
      <div className="notif-head">
        <h2>Notifications</h2>
        {unread > 0 && <button type="button" className="btn btn-sm btn-link p-0" onClick={markAll}>Mark all as read</button>}
      </div>
      <div className="notif-list">
        {error && <div className="notif-empty">{error}</div>}
        {!error && rows === null && <div className="notif-empty">Loading...</div>}
        {!error && rows && rows.length === 0 && (
          <div className="notif-empty"><i className="bi bi-check2-circle d-block fs-3 mb-1" aria-hidden="true" />You are all caught up.</div>
        )}
        {!error && rows && rows.map((n) => (
          <button type="button" key={n.id} className={`notif-item${n.read ? '' : ' unread'}`} onClick={() => open(n)}>
            <span className="dot" aria-hidden="true" />
            <span className="min-w-0">
              <span className="t d-block">{n.title}{!n.read && <span className="visually-hidden"> (unread)</span>}</span>
              <span className="m">{n.message}</span>
              <span className="w d-block">{fmtRelative(n.createdAt)}</span>
            </span>
          </button>
        ))}
      </div>
      <div className="notif-foot"><Link to={`${home}/notifications`} onClick={() => onClose(false)}>View all notifications</Link></div>
    </div>
  );
}

/** Ctrl/Cmd+K: jump to any page of the current role or run an account action without touching the mouse. */
function CommandPalette({ items, actions, onClose }) {
  const navigate = useNavigate();
  const [q, setQ] = useState('');
  const [idx, setIdx] = useState(0);
  const inputRef = useRef(null);
  const listRef = useRef(null);

  useEffect(() => {
    const previous = document.activeElement;
    inputRef.current?.focus();
    return () => { previous?.focus?.(); };
  }, []);

  const entries = useMemo(() => [
    ...items.map((i) => ({ id: `page:${i.to}`, group: 'Pages', icon: i.icon, label: i.label, hint: i.group || '', run: () => navigate(i.to) })),
    ...actions.map((a) => ({ ...a, group: 'Actions' })),
  ], [items, actions, navigate]);

  const shown = useMemo(() => {
    const terms = q.trim().toLowerCase().split(/\s+/).filter(Boolean);
    if (!terms.length) return entries;
    return entries.filter((e) => {
      const hay = `${e.label} ${e.hint || ''} ${e.keywords || ''}`.toLowerCase();
      return terms.every((t) => hay.includes(t));
    });
  }, [entries, q]);

  useEffect(() => { setIdx(0); }, [q]);
  useEffect(() => { listRef.current?.querySelector('[aria-selected="true"]')?.scrollIntoView?.({ block: 'nearest' }); }, [idx, shown]);

  const choose = (entry) => { if (!entry) return; onClose(); entry.run(); };
  const onKeyDown = (e) => {
    if (e.key === 'Escape') { e.preventDefault(); onClose(); return; }
    if (e.key === 'Tab') { e.preventDefault(); return; }
    if (!shown.length) return;
    if (e.key === 'ArrowDown') { e.preventDefault(); setIdx((i) => (i + 1) % shown.length); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); setIdx((i) => (i - 1 + shown.length) % shown.length); }
    else if (e.key === 'Home') { e.preventDefault(); setIdx(0); }
    else if (e.key === 'End') { e.preventDefault(); setIdx(shown.length - 1); }
    else if (e.key === 'Enter') { e.preventDefault(); choose(shown[idx]); }
  };

  return (
    <div className="cmdk-overlay" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="cmdk" role="dialog" aria-modal="true" aria-label="Search pages and actions">
        <div className="cmdk-input">
          <i className="bi bi-search" aria-hidden="true" />
          <input ref={inputRef} value={q} onChange={(e) => setQ(e.target.value)} onKeyDown={onKeyDown}
            placeholder="Search pages and actions" aria-label="Search pages and actions" autoComplete="off" spellCheck={false}
            role="combobox" aria-expanded="true" aria-controls="cmdk-list" aria-activedescendant={shown[idx] ? `cmdk-${idx}` : undefined} />
        </div>
        <ul className="cmdk-list" id="cmdk-list" role="listbox" ref={listRef}>
          {shown.length === 0 && <li className="cmdk-empty" role="presentation">Nothing matches &quot;{q}&quot;.</li>}
          {shown.map((e, i) => (
            <li key={e.id} role="presentation">
              {(i === 0 || shown[i - 1].group !== e.group) && <div className="cmdk-group" role="presentation">{e.group}</div>}
              <div id={`cmdk-${i}`} role="option" aria-selected={i === idx} className="cmdk-item" onMouseEnter={() => setIdx(i)} onClick={() => choose(e)}>
                <i className={`bi bi-${e.icon}`} aria-hidden="true" />
                <span>{e.label}</span>
                {e.hint && <span className="hint">{e.hint}</span>}
              </div>
            </li>
          ))}
        </ul>
        <div className="cmdk-foot" aria-hidden="true">
          <span><kbd><i className="bi bi-arrow-up" /></kbd><kbd><i className="bi bi-arrow-down" /></kbd> to move</span>
          <span><kbd>Enter</kbd> to open</span>
          <span><kbd>Esc</kbd> to close</span>
        </div>
      </div>
    </div>
  );
}

/** App shell: navigation rail, top bar with search and notifications, live unread count (WebSocket plus polling fallback). */
export default function Layout({ role }) {
  const { user, logout } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [theme, toggleTheme] = useTheme();
  const [railOpen, setRailOpen] = useState(false);
  const [unread, setUnread] = useState(0);
  const [pwd, setPwd] = useState(false);
  const [account, setAccount] = useState(false);
  const [menu, setMenu] = useState(false);
  const [notif, setNotif] = useState(false);
  const [palette, setPalette] = useState(false);
  const socketRef = useRef(null);
  const mainRef = useRef(null);
  const railOpenedRef = useRef(false);
  const menuBtnRef = useRef(null);
  const menuRef = useRef(null);
  const notifBtnRef = useRef(null);
  const notifRef = useRef(null);
  const railCloseRef = useRef(null);
  const navBtnRef = useRef(null);
  const firstRender = useRef(true);

  const home = ROLE_HOME[role] || '/';
  const items = useMemo(() => NAV[role] || [], [role]);
  const groups = useMemo(() => navGroups(items), [items]);

  /** The rail item whose path is the longest prefix of the current page, so /recruiter/jobs/new lights "Create job" and not also "Manage jobs". */
  const activeTo = useMemo(() => {
    const path = pathname.replace(/\/+$/, '') || '/';
    let best = null;
    items.forEach((i) => {
      if ((path === i.to || path.startsWith(`${i.to}/`)) && (!best || i.to.length > best.length)) best = i.to;
    });
    return best;
  }, [items, pathname]);
  usePageTitle(items.find((i) => i.to === activeTo)?.label);

  const loadCount = useCallback(() => {
    api.get('/notifications/count').then((r) => setUnread(r.data.unread ?? r.data.count ?? 0)).catch(() => {});
  }, []);

  useEffect(() => {
    loadCount();
    const poll = setInterval(loadCount, 60000);
    socketRef.current = connectSocket({
      '/user/queue/notifications': (n) => {
        setUnread((c) => c + 1);
        toast.info(n.title ? `${n.title}: ${n.message}` : n.message);
        window.dispatchEvent(new CustomEvent('jq:notification', { detail: n }));
        window.dispatchEvent(new CustomEvent('jq:data-changed'));
      },
    });
    return () => { clearInterval(poll); socketRef.current?.disconnect(); };
  }, [loadCount, toast]);

  useEffect(() => {
    const h = () => loadCount();
    window.addEventListener('jq:notifications-changed', h);
    return () => window.removeEventListener('jq:notifications-changed', h);
  }, [loadCount]);

  // A new page: close anything open, start at the top and move focus to the content so screen readers announce it.
  useEffect(() => {
    setRailOpen(false); setMenu(false); setNotif(false);
    if (firstRender.current) { firstRender.current = false; return; }
    window.scrollTo?.(0, 0);
    mainRef.current?.focus({ preventScroll: true });
  }, [pathname]);

  // Ctrl/Cmd+K opens the palette from anywhere.
  useEffect(() => {
    const onKey = (e) => {
      if ((e.ctrlKey || e.metaKey) && !e.shiftKey && !e.altKey && e.key.toLowerCase() === 'k') { e.preventDefault(); setPalette((p) => !p); }
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, []);

  // Drawer on small screens: Escape closes it and focus moves in and back out.
  useEffect(() => {
    if (railOpen) {
      railOpenedRef.current = true;
      railCloseRef.current?.focus();
      const onKey = (e) => { if (e.key === 'Escape') setRailOpen(false); };
      document.addEventListener('keydown', onKey);
      return () => document.removeEventListener('keydown', onKey);
    }
    if (railOpenedRef.current) { railOpenedRef.current = false; navBtnRef.current?.focus(); }
    return undefined;
  }, [railOpen]);

  const closeMenu = useCallback((restore) => { setMenu(false); if (restore) menuBtnRef.current?.focus(); }, []);
  const closeNotif = useCallback((restore) => { setNotif(false); if (restore) notifBtnRef.current?.focus(); }, []);
  useDismiss(menuRef, menu, closeMenu);
  useDismiss(notifRef, notif, closeNotif);

  useEffect(() => { if (menu) menuRef.current?.querySelector('[role="menuitem"]')?.focus(); }, [menu]);
  const onMenuKey = (e) => {
    if (e.key !== 'ArrowDown' && e.key !== 'ArrowUp') return;
    e.preventDefault();
    const els = [...menuRef.current.querySelectorAll('[role="menuitem"]')];
    const at = els.indexOf(document.activeElement);
    els[(at + (e.key === 'ArrowDown' ? 1 : -1) + els.length) % els.length]?.focus();
  };

  const doLogout = async () => { setMenu(false); await logout(); navigate('/login'); };
  const actions = useMemo(() => [
    { id: 'theme', icon: theme === 'dark' ? 'sun' : 'moon-stars', label: theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme', keywords: 'appearance mode colour color', run: toggleTheme },
    { id: 'ai', icon: 'stars', label: 'Ask the AI assistant', keywords: 'help chat', run: () => window.dispatchEvent(new CustomEvent('jq:open-assistant')) },
    { id: 'account', icon: 'person-circle', label: 'My account', keywords: 'profile picture avatar e-mail preferences', run: () => setAccount(true) },
    { id: 'password', icon: 'key', label: 'Change password', keywords: 'security', run: () => setPwd(true) },
    { id: 'logout', icon: 'box-arrow-right', label: 'Sign out', keywords: 'log out', run: doLogout },
  ], [theme, toggleTheme]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="app-shell">
      <a href="#main" className="skip-link" onClick={(e) => { e.preventDefault(); mainRef.current?.focus(); }}>Skip to content</a>

      <div className={`rail${railOpen ? ' open' : ''}`} id="rail">
        <div className="rail-head">
          <Link to={home} className="rail-brand" aria-label="JobQuench home">
            <BrandMark />
            <span className="brand-word">JobQuench</span>
          </Link>
          <button type="button" ref={railCloseRef} className="rail-close d-lg-none" aria-label="Close navigation" onClick={() => setRailOpen(false)}><i className="bi bi-x-lg" aria-hidden="true" /></button>
        </div>
        <div className="rail-role"><i className={`bi bi-${ROLE_ICON[role] || 'person'}`} aria-hidden="true" />{ROLE_LABEL[role]} workspace</div>

        <nav className="rail-nav" aria-label="Main">
          {groups.map((g, gi) => (
            <div className="rail-group" key={g.label || `group-${gi}`}>
              {g.label && <div className="rail-group-label">{g.label}</div>}
              <ul>
                {g.items.map((i) => {
                  const active = i.to === activeTo;
                  return (
                    <li key={i.to}>
                      <Link to={i.to} className={`rail-link${active ? ' active' : ''}`} aria-current={active ? 'page' : undefined}>
                        <i className={`bi bi-${i.icon}`} aria-hidden="true" />
                        <span className="label">{i.label}</span>
                        {i.notify && unread > 0 && <span className="rail-count">{unread > 99 ? '99+' : unread}<span className="visually-hidden"> unread</span></span>}
                      </Link>
                    </li>
                  );
                })}
              </ul>
            </div>
          ))}
        </nav>

        <div className="rail-foot" ref={menuRef}>
          {menu && (
            <div className="pop pop-up" role="menu" aria-label="Account" onKeyDown={onMenuKey}>
              <div className="menu-meta">{user?.email}</div>
              <ul className="menu-list">
                <li><button type="button" role="menuitem" className="menu-item" onClick={() => { setMenu(false); setAccount(true); }}><i className="bi bi-person-circle" aria-hidden="true" />My account</button></li>
                <li><button type="button" role="menuitem" className="menu-item" onClick={() => { setMenu(false); setPwd(true); }}><i className="bi bi-key" aria-hidden="true" />Change password</button></li>
                <li><button type="button" role="menuitem" className="menu-item danger" onClick={doLogout}><i className="bi bi-box-arrow-right" aria-hidden="true" />Sign out</button></li>
              </ul>
            </div>
          )}
          <button type="button" ref={menuBtnRef} className="user-card" aria-haspopup="menu" aria-expanded={menu} onClick={() => setMenu((m) => !m)}>
            <Avatar userId={user?.id} name={user?.fullName} hasAvatar={user?.hasAvatar} size={36} />
            <span className="meta"><span className="name">{user?.fullName}</span><span className="role">{ROLE_LABEL[role]}</span></span>
            <i className="bi bi-chevron-expand" aria-hidden="true" />
          </button>
        </div>
      </div>
      <div className={`rail-backdrop${railOpen ? ' show' : ''}`} onClick={() => setRailOpen(false)} aria-hidden="true" />

      <div className="stage">
        <header className="topbar">
          <button type="button" ref={navBtnRef} className="icon-btn d-lg-none" aria-label="Open navigation" aria-controls="rail" aria-expanded={railOpen} onClick={() => setRailOpen(true)}>
            <i className="bi bi-list" aria-hidden="true" />
          </button>
          <button type="button" className="cmdk-trigger" onClick={() => setPalette(true)} aria-label="Search pages and actions" aria-keyshortcuts="Control+K Meta+K">
            <i className="bi bi-search" aria-hidden="true" />
            <span className="hint">Search pages and actions</span>
            <kbd>{IS_MAC ? '⌘ K' : 'Ctrl K'}</kbd>
          </button>
          <div className="topbar-actions">
            <button type="button" className="icon-btn" onClick={toggleTheme} aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'} title={theme === 'dark' ? 'Light theme' : 'Dark theme'}>
              <i className={`bi bi-${theme === 'dark' ? 'sun' : 'moon-stars'}`} aria-hidden="true" />
            </button>
            <div className="pop-anchor" ref={notifRef}>
              <button type="button" ref={notifBtnRef} className="icon-btn" aria-haspopup="dialog" aria-expanded={notif}
                aria-label={unread > 0 ? `Notifications, ${unread} unread` : 'Notifications'} onClick={() => setNotif((n) => !n)}>
                <i className="bi bi-bell" aria-hidden="true" />
                {unread > 0 && <span className="icon-badge" aria-hidden="true">{unread > 99 ? '99+' : unread}</span>}
              </button>
              {notif && <NotificationPanel home={home} unread={unread} onClose={closeNotif} />}
            </div>
          </div>
        </header>

        <main id="main" ref={mainRef} className="content" tabIndex={-1}>
          <Outlet />
        </main>
      </div>

      {palette && <CommandPalette items={items} actions={actions} onClose={() => setPalette(false)} />}
      <ChangePasswordModal show={pwd} onClose={() => setPwd(false)} />
      <AccountModal show={account} onClose={() => setAccount(false)} />
      <AiAssistant />
    </div>
  );
}
