// End-to-end smoke test against a RUNNING backend with sample_data.sql loaded.
//   node scripts/smoke-test.mjs [baseUrl]        (Node 18+; no dependencies)
const base = process.argv[2] || process.env.BASE_URL || 'http://localhost:8080';
const accounts = {
  admin: ['admin@jobquench.com', process.env.ADMIN_PASSWORD || 'Admin@12345'],
  officer: ['officer@jobquench.com', 'Password@123'],
  recruiter: ['recruiter@technova.example.com', 'Password@123'],
  student: ['student1@jobquench.com', 'Password@123'],
  alumni: ['alumni@jobquench.com', 'Password@123'],
};
let passed = 0; let failed = 0;
const tokens = {};

async function call(method, path, { token, body } = {}) {
  const res = await fetch(base + path, {
    method,
    headers: { ...(body ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  let data = null;
  try { data = await res.json(); } catch { /* empty body */ }
  return { status: res.status, data };
}
function check(name, ok, detail = '') {
  if (ok) { passed++; console.log(`  ok   ${name}`); } else { failed++; console.log(`  FAIL ${name} ${detail}`); }
}

console.log(`Smoke test against ${base}`);
for (const [role, [email, password]] of Object.entries(accounts)) {
  const r = await call('POST', '/api/auth/login', { body: { email, password } });
  tokens[role] = r.data?.token;
  check(`login as ${role}`, r.status === 200 && !!tokens[role], `status ${r.status}`);
}
let r = await call('POST', '/api/auth/login', { body: { email: accounts.admin[0], password: 'wrong-password' } });
check('wrong password is rejected', r.status === 401 || r.status === 400, `status ${r.status}`);
r = await call('GET', '/api/jobs');
check('anonymous request is rejected (401)', r.status === 401, `status ${r.status}`);

r = await call('GET', '/api/admin/stats', { token: tokens.admin });
check('admin can read system stats', r.status === 200 && typeof r.data?.totalUsers === 'number');
r = await call('GET', '/api/admin/stats', { token: tokens.student });
check('student is forbidden from admin stats (403)', r.status === 403, `status ${r.status}`);

for (const role of Object.keys(accounts)) {
  r = await call('GET', '/api/dashboard', { token: tokens[role] });
  check(`dashboard for ${role}`, r.status === 200, `status ${r.status}`);
}
r = await call('GET', '/api/jobs?page=0&size=5', { token: tokens.student });
check('student can list jobs (paged)', r.status === 200 && Array.isArray(r.data?.content));
r = await call('GET', '/api/jobs/recommended', { token: tokens.student });
check('student gets rule-based job recommendations', r.status === 200);
r = await call('GET', '/api/applications/my', { token: tokens.student });
check('student can list own applications', r.status === 200);
r = await call('GET', '/api/applications', { token: tokens.officer });
check('officer can list all applications', r.status === 200);
r = await call('GET', '/api/applications', { token: tokens.student });
check('student cannot list all applications (403)', r.status === 403, `status ${r.status}`);
r = await call('GET', '/api/companies/my', { token: tokens.recruiter });
check('recruiter can read own company', r.status === 200 || r.status === 404, `status ${r.status}`);
r = await call('GET', '/api/reports/overview', { token: tokens.officer });
check('officer can run the overview report', r.status === 200 && Array.isArray(r.data?.columns));
r = await call('GET', '/api/drives?size=5', { token: tokens.student });
check('student can list drives', r.status === 200);
r = await call('GET', '/api/alumni?size=5', { token: tokens.student });
check('student can browse alumni', r.status === 200);
r = await call('POST', '/api/jobs', { token: tokens.recruiter, body: { title: '' } });
check('invalid job payload returns 400 with field errors', r.status === 400, `status ${r.status}`);

const out = await call('POST', '/api/auth/logout', { token: tokens.student });
check('logout succeeds', out.status === 200 || out.status === 204, `status ${out.status}`);
r = await call('GET', '/api/jobs', { token: tokens.student });
check('token is rejected after logout', r.status === 401, `status ${r.status}`);

console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed ? 1 : 0);
