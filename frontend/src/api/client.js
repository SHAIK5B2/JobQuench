import axios from 'axios';

export const TOKEN_KEY = 'jq_token';
export const getToken = () => {
  try { return localStorage.getItem(TOKEN_KEY); } catch { return null; }
};
export const setToken = (t) => {
  try { t ? localStorage.setItem(TOKEN_KEY, t) : localStorage.removeItem(TOKEN_KEY); } catch { /* storage unavailable */ }
};

export const API_BASE = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({ baseURL: API_BASE, timeout: 30000 });

api.interceptors.request.use((config) => {
  const token = getToken();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// Tell every mounted list/page that data may have changed after a successful write, so it reloads itself.
const QUIET = /\/(auth|ai|messages|chat|notifications)(\/|$)/;
let changeTimer = null;
export function announceDataChanged() {
  clearTimeout(changeTimer);
  changeTimer = setTimeout(() => window.dispatchEvent(new CustomEvent('jq:data-changed')), 250);
}

/** Reads a Blob as text (some older browsers and test environments have no Blob.text()). */
function blobText(blob) {
  if (typeof blob.text === 'function') return blob.text();
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(reader.error);
    reader.readAsText(blob);
  });
}

api.interceptors.response.use(
  (r) => {
    const method = (r.config?.method || 'get').toLowerCase();
    if (method !== 'get' && !QUIET.test(r.config?.url || '')) announceDataChanged();
    return r;
  },
  async (err) => {
    // File downloads are requested as blobs, so when the server answers with a JSON error (for example "file is missing")
    // the body arrives as a Blob. Decode it so errorMessage() can show the server's own message.
    const body = err?.response?.data;
    if (typeof Blob !== 'undefined' && body instanceof Blob && /json/i.test(body.type || '')) {
      try { err.response.data = JSON.parse(await blobText(body)); } catch { /* keep the blob */ }
    }
    const url = err?.config?.url || '';
    if (err?.response?.status === 401 && !url.includes('/auth/login')) {
      window.dispatchEvent(new CustomEvent('jq:unauthorized'));
    }
    return Promise.reject(err);
  },
);

/** Human readable message for any failed request. */
export function errorMessage(err, fallback = 'Something went wrong. Please try again.') {
  if (!err) return fallback;
  if (err.code === 'ECONNABORTED') return 'The server took too long to respond.';
  if (!err.response) return 'Cannot reach the server. Check that the backend is running.';
  const d = err.response.data;
  if (d && typeof d === 'object') {
    if (d.fieldErrors && Object.keys(d.fieldErrors).length) return Object.values(d.fieldErrors).join('. ');
    if (d.message) return d.message;
  }
  return fallback;
}

/** Field level validation errors from the API ({field: message}) or an empty object. */
export function fieldErrors(err) {
  return err?.response?.data?.fieldErrors || {};
}

/** Downloads a file through an authenticated request (blob) and hands it to the browser. */
export async function downloadFile(url, params, fallbackName = 'download') {
  const res = await api.get(url, { params, responseType: 'blob' });
  const cd = res.headers['content-disposition'] || '';
  const m = /filename\*?=(?:UTF-8'')?"?([^";]+)"?/i.exec(cd);
  const name = m ? decodeURIComponent(m[1]) : fallbackName;
  const href = URL.createObjectURL(res.data);
  const a = document.createElement('a');
  a.href = href;
  a.download = name;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(href), 1000);
}

/** Opens an authenticated file (e.g. a PDF resume) in a new tab. */
export async function openFile(url, params) {
  const res = await api.get(url, { params, responseType: 'blob' });
  const href = URL.createObjectURL(res.data);
  window.open(href, '_blank', 'noopener');
  setTimeout(() => URL.revokeObjectURL(href), 60000);
}

export default api;
