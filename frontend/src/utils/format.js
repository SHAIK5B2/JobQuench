export const fmtDate = (v) => {
  if (!v) return '-';
  const d = new Date(v);
  return isNaN(d) ? String(v) : d.toLocaleDateString(undefined, { day: '2-digit', month: 'short', year: 'numeric' });
};
export const fmtDateTime = (v) => {
  if (!v) return '-';
  const d = new Date(v);
  return isNaN(d) ? String(v) : d.toLocaleString(undefined, { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
};
/** "5 minutes ago", "Yesterday", or a short date for anything older than a week. */
export const fmtRelative = (v) => {
  if (!v) return '-';
  const d = new Date(v);
  if (isNaN(d)) return String(v);
  const secs = Math.round((Date.now() - d.getTime()) / 1000);
  if (secs < 45) return 'Just now';
  const mins = Math.round(secs / 60);
  if (mins < 60) return `${mins} min ago`;
  const hrs = Math.round(mins / 60);
  if (hrs < 24) return `${hrs} hr ago`;
  const days = Math.round(hrs / 24);
  if (days === 1) return 'Yesterday';
  if (days < 7) return `${days} days ago`;
  return d.toLocaleDateString(undefined, { day: '2-digit', month: 'short' });
};
export const fmtTime = (v) => (v ? String(v).slice(0, 5) : '-');
export const fmtLpa = (v) => (v === null || v === undefined || v === '' ? '-' : `${Number(v).toFixed(2)} LPA`);
export const fmtSize = (b) => {
  if (b === null || b === undefined) return '-';
  if (b < 1024) return `${b} B`;
  if (b < 1048576) return `${(b / 1024).toFixed(1)} KB`;
  return `${(b / 1048576).toFixed(1)} MB`;
};
/** SELECTED_FOR_INTERVIEW -> "Selected For Interview" */
export const pretty = (s) => (s ? String(s).toLowerCase().split('_').map((w) => w.charAt(0).toUpperCase() + w.slice(1)).join(' ') : '-');
export const toLocalInput = (v) => (v ? String(v).slice(0, 16) : '');
/** First name for greetings: "Shaik Anwar Hussain" -> "Shaik". */
export const firstName = (name) => (name || '').trim().split(/\s+/)[0] || '';
export const initials = (name) => (name || '?').split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('');

export const ROLE_HOME = {
  STUDENT: '/student',
  RECRUITER: '/recruiter',
  PLACEMENT_OFFICER: '/officer',
  ADMIN: '/admin',
  ALUMNI: '/alumni',
};
export const ROLE_LABEL = {
  STUDENT: 'Student', RECRUITER: 'Recruiter', PLACEMENT_OFFICER: 'Placement Officer', ADMIN: 'Administrator', ALUMNI: 'Alumni',
};
