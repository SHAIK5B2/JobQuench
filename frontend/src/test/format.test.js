import { describe, expect, it } from 'vitest';
import { fmtDate, fmtLpa, fmtSize, fmtTime, initials, pretty, toLocalInput } from '../utils/format';
import { TRANSITIONS } from '../utils/transitions';

describe('format utils', () => {
  it('prettifies enum names', () => {
    expect(pretty('INTERVIEW_SCHEDULED')).toBe('Interview Scheduled');
    expect(pretty(null)).toBe('-');
  });
  it('formats packages', () => {
    expect(fmtLpa(12)).toBe('12.00 LPA');
    expect(fmtLpa(null)).toBe('-');
    expect(fmtLpa('')).toBe('-');
  });
  it('formats file sizes', () => {
    expect(fmtSize(500)).toBe('500 B');
    expect(fmtSize(2048)).toBe('2.0 KB');
    expect(fmtSize(3 * 1048576)).toBe('3.0 MB');
    expect(fmtSize(undefined)).toBe('-');
  });
  it('formats dates, times and initials', () => {
    expect(fmtDate(undefined)).toBe('-');
    expect(fmtDate('not-a-date')).toBe('not-a-date');
    expect(fmtTime('09:30:00')).toBe('09:30');
    expect(toLocalInput('2026-12-05T10:15:00')).toBe('2026-12-05T10:15');
    expect(initials('Shaik Anwar Hussain')).toBe('SA');
  });
});

describe('application workflow transitions', () => {
  it('leaves the offered decision to the student (no staff transitions)', () => {
    expect(TRANSITIONS.OFFERED).toEqual([]);
  });
  it('lets staff move a selected candidate to offered', () => {
    expect(TRANSITIONS.SELECTED).toContain('OFFERED');
  });
  it('has no outgoing transitions from rejected', () => {
    expect(TRANSITIONS.REJECTED || []).toEqual([]);
  });
});
