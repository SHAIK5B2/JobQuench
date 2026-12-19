import { AxiosError } from 'axios';
import { describe, expect, it } from 'vitest';
import api, { errorMessage } from '../api/client';

// An adapter that fails the way the browser does for a download: the error body arrives as a Blob.
function failingWith(status, text, type) {
  return (config) => Promise.reject(new AxiosError('Request failed', 'ERR_BAD_REQUEST', config, null, {
    status, statusText: 'Error', headers: {}, config, data: new Blob([text], { type }),
  }));
}

describe('failed file downloads', () => {
  it('show the message the server sent', async () => {
    const body = JSON.stringify({ status: 404, message: 'Your resume file is missing on the server. Please upload it again from Resumes & Documents.' });
    const err = await api.get('/students/8/resume/download', { responseType: 'blob', adapter: failingWith(404, body, 'application/json') }).catch((e) => e);
    expect(errorMessage(err)).toBe('Your resume file is missing on the server. Please upload it again from Resumes & Documents.');
  });

  it('fall back to the generic text when the body is not JSON', async () => {
    const err = await api.get('/students/8/resume/download', { responseType: 'blob', adapter: failingWith(502, '<html>Bad gateway</html>', 'text/html') }).catch((e) => e);
    expect(errorMessage(err)).toBe('Something went wrong. Please try again.');
  });
});
