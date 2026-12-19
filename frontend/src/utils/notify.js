/** The API stores some links without the role prefix (/surveys, /chat?c=1) or pointing at routes that do not exist. */
export function resolveLink(link, home) {
  if (!link) return null;
  const path = link.split('?')[0];
  if (/^\/(surveys|chat|reviews)$/.test(path)) return `${home}${path}`;
  if (path === '/recruiter/dashboard') return '/recruiter';
  if (path === '/student/documents') return '/student/resumes';
  return path;
}

/** Tells the shell (unread badge, notifications panel) and the notifications page to reload. */
export const notifyChanged = () => window.dispatchEvent(new CustomEvent('jq:notifications-changed'));
