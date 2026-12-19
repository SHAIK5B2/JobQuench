// Navigation for each role, grouped for the rail. Items with no `group` render without a heading.
// Chat is student <-> alumni only (ChatController/ChatService), so only those roles list it.
// Every path here has a matching route in App.jsx.
export const NAV = {
  STUDENT: [
    { to: '/student', label: 'Dashboard', icon: 'speedometer2', end: true },
    { to: '/student/jobs', label: 'Find jobs', icon: 'briefcase', group: 'Career' },
    { to: '/student/applications', label: 'My applications', icon: 'send-check', group: 'Career' },
    { to: '/student/drives', label: 'Placement drives', icon: 'calendar-event', group: 'Career' },
    { to: '/student/interviews', label: 'Interview schedule', icon: 'camera-video', group: 'Career' },
    { to: '/student/placement', label: 'Placement status', icon: 'trophy', group: 'Career' },
    { to: '/student/profile', label: 'My profile', icon: 'person-badge', group: 'Profile' },
    { to: '/student/resumes', label: 'Resumes and documents', icon: 'file-earmark-person', group: 'Profile' },
    { to: '/student/resume-analyzer', label: 'Resume analyzer', icon: 'clipboard-data', group: 'Profile' },
    { to: '/student/skill-gap', label: 'Skill gap', icon: 'bullseye', group: 'Career' },
    { to: '/student/courses', label: 'Skill development', icon: 'mortarboard', group: 'Profile' },
    { to: '/student/alumni', label: 'Alumni directory', icon: 'people', group: 'Community' },
    { to: '/student/mentorship', label: 'Mentorship', icon: 'person-heart', group: 'Community' },
    { to: '/student/chat', label: 'Chat', icon: 'chat-dots', group: 'Community' },
    { to: '/student/reviews', label: 'Company reviews', icon: 'star', group: 'Community' },
    { to: '/student/surveys', label: 'Surveys', icon: 'clipboard-check', group: 'Community' },
    { to: '/student/feedback', label: 'Feedback', icon: 'megaphone', group: 'Community' },
    { to: '/student/notifications', label: 'Notifications', icon: 'bell', group: 'Inbox', notify: true },
  ],
  RECRUITER: [
    { to: '/recruiter', label: 'Dashboard', icon: 'speedometer2', end: true },
    { to: '/recruiter/jobs', label: 'Manage jobs', icon: 'briefcase', group: 'Hiring' },
    { to: '/recruiter/jobs/new', label: 'Create job', icon: 'plus-circle', group: 'Hiring' },
    { to: '/recruiter/applications', label: 'Applicants', icon: 'people', group: 'Hiring' },
    { to: '/recruiter/interviews', label: 'Interviews', icon: 'camera-video', group: 'Hiring' },
    { to: '/recruiter/company', label: 'Company profile', icon: 'building', group: 'Company' },
    { to: '/recruiter/analytics', label: 'Recruitment analytics', icon: 'graph-up', group: 'Company' },
    { to: '/recruiter/notifications', label: 'Notifications', icon: 'bell', group: 'Inbox', notify: true },
  ],
  PLACEMENT_OFFICER: [
    { to: '/officer', label: 'Dashboard', icon: 'speedometer2', end: true },
    { to: '/officer/students', label: 'Students', icon: 'mortarboard', group: 'People' },
    { to: '/officer/companies', label: 'Companies', icon: 'building', group: 'People' },
    { to: '/officer/recruiters', label: 'Recruiters', icon: 'person-workspace', group: 'People' },
    { to: '/officer/alumni', label: 'Alumni', icon: 'people', group: 'People' },
    { to: '/officer/jobs', label: 'Approve jobs', icon: 'briefcase', group: 'Hiring' },
    { to: '/officer/drives', label: 'Placement drives', icon: 'calendar-event', group: 'Hiring' },
    { to: '/officer/interviews', label: 'Interviews', icon: 'camera-video', group: 'Hiring' },
    { to: '/officer/applications', label: 'Applications', icon: 'send-check', group: 'Hiring' },
    { to: '/officer/placements', label: 'Placements', icon: 'trophy', group: 'Hiring' },
    { to: '/officer/documents', label: 'Document verification', icon: 'patch-check', group: 'Review' },
    { to: '/officer/reviews', label: 'Review moderation', icon: 'star', group: 'Review' },
    { to: '/officer/surveys', label: 'Surveys', icon: 'clipboard-data', group: 'Review' },
    { to: '/officer/feedback', label: 'Feedback', icon: 'megaphone', group: 'Review' },
    { to: '/officer/courses', label: 'Courses', icon: 'journal-bookmark', group: 'Programs' },
    { to: '/officer/analytics', label: 'Placement analytics', icon: 'graph-up', group: 'Programs' },
    { to: '/officer/reports', label: 'Reports and analytics', icon: 'bar-chart-line', group: 'Programs' },
    { to: '/officer/notifications', label: 'Notifications', icon: 'bell', group: 'Inbox', notify: true },
  ],
  ADMIN: [
    { to: '/admin', label: 'Dashboard', icon: 'speedometer2', end: true },
    { to: '/admin/users', label: 'User management', icon: 'people', group: 'People' },
    { to: '/admin/roles', label: 'Role management', icon: 'shield-lock', group: 'People' },
    { to: '/admin/departments', label: 'Departments', icon: 'diagram-3', group: 'Setup' },
    { to: '/admin/academic-years', label: 'Academic years', icon: 'calendar3', group: 'Setup' },
    { to: '/admin/companies', label: 'Companies', icon: 'building', group: 'Setup' },
    { to: '/admin/settings', label: 'System configuration', icon: 'gear', group: 'Setup' },
    { to: '/admin/audit-logs', label: 'Audit logs', icon: 'journal-text', group: 'Operations' },
    { to: '/admin/backups', label: 'Backups', icon: 'database', group: 'Operations' },
    { to: '/admin/notifications', label: 'Notifications', icon: 'bell', group: 'Inbox', notify: true },
  ],
  ALUMNI: [
    { to: '/alumni', label: 'Dashboard', icon: 'speedometer2', end: true },
    { to: '/alumni/profile', label: 'My profile', icon: 'person-badge', group: 'Network' },
    { to: '/alumni/opportunities', label: 'Opportunities', icon: 'briefcase', group: 'Network' },
    { to: '/alumni/mentorship', label: 'Mentorship requests', icon: 'person-heart', group: 'Network' },
    { to: '/alumni/chat', label: 'Chat', icon: 'chat-dots', group: 'Network' },
    { to: '/alumni/reviews', label: 'Company reviews', icon: 'star', group: 'Community' },
    { to: '/alumni/surveys', label: 'Surveys', icon: 'clipboard-check', group: 'Community' },
    { to: '/alumni/notifications', label: 'Notifications', icon: 'bell', group: 'Inbox', notify: true },
  ],
};

/** Splits a role's flat NAV list into rail sections, keeping order. Consecutive items share a section when their group matches. */
export function navGroups(items = []) {
  const out = [];
  items.forEach((item) => {
    const label = item.group || '';
    const last = out[out.length - 1];
    if (last && last.label === label) last.items.push(item);
    else out.push({ label, items: [item] });
  });
  return out;
}
