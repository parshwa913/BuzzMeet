/**
 * Timezone unit tests for client.js utilities
 * Run with: npm test (or vitest / jest depending on project config)
 *
 * These scenarios mirror Microsoft Teams/Outlook timezone behavior.
 */

import { parseApiDateTime, toUtcISOString, formatInTimeZone, toLocalDateTimeInput, getBrowserTimeZone } from './client';

// ─── 1. UTC ↔ Local Conversion ────────────────────────────────────────────────

describe('parseApiDateTime', () => {
  test('parses ISO UTC string with Z suffix', () => {
    const date = parseApiDateTime('2026-07-01T10:00:00Z');
    expect(date.getTime()).toBe(new Date('2026-07-01T10:00:00Z').getTime());
  });

  test('parses ISO UTC string with +00:00 offset', () => {
    const date = parseApiDateTime('2026-07-01T10:00:00+00:00');
    expect(date.getTime()).toBe(new Date('2026-07-01T10:00:00Z').getTime());
  });

  test('parses legacy bare datetime string as UTC (yyyy-MM-dd HH:mm:ss)', () => {
    const date = parseApiDateTime('2026-07-01 10:00:00');
    expect(date.getTime()).toBe(new Date('2026-07-01T10:00:00Z').getTime());
  });

  test('parses ISO offset string and converts to UTC', () => {
    // IST is UTC+5:30, so 15:30 IST = 10:00 UTC
    const date = parseApiDateTime('2026-07-01T15:30:00+05:30');
    expect(date.getTime()).toBe(new Date('2026-07-01T10:00:00Z').getTime());
  });

  test('returns NaN for invalid input', () => {
    expect(Number.isNaN(parseApiDateTime('not-a-date').getTime())).toBe(true);
    expect(Number.isNaN(parseApiDateTime('').getTime())).toBe(true);
    expect(Number.isNaN(parseApiDateTime(null).getTime())).toBe(true);
  });

  test('passes through Date object unchanged', () => {
    const d = new Date('2026-07-01T10:00:00Z');
    expect(parseApiDateTime(d)).toBe(d);
  });
});

describe('toUtcISOString', () => {
  test('converts datetime-local input string to UTC ISO', () => {
    // "2026-07-01T15:30" in a browser set to IST (UTC+5:30)
    // new Date("2026-07-01T15:30") interprets as local time → UTC would be 10:00
    // We verify the output ends with Z (is UTC)
    const result = toUtcISOString('2026-07-01T10:00');
    expect(result).toMatch(/Z$/);
    expect(typeof result).toBe('string');
  });

  test('idempotent on already UTC ISO string', () => {
    const utc = '2026-07-01T10:00:00.000Z';
    const result = toUtcISOString(utc);
    expect(new Date(result).getTime()).toBe(new Date(utc).getTime());
  });

  test('handles Date object', () => {
    const d = new Date('2026-07-01T10:00:00Z');
    expect(toUtcISOString(d)).toBe('2026-07-01T10:00:00.000Z');
  });

  test('returns null/undefined unchanged', () => {
    expect(toUtcISOString(null)).toBeNull();
    expect(toUtcISOString(undefined)).toBeUndefined();
    expect(toUtcISOString('')).toBe('');
  });
});

// ─── 2. formatInTimeZone — Timezone Display ────────────────────────────────────

describe('formatInTimeZone', () => {
  const utcTime = '2026-07-01T10:00:00Z'; // Wed Jul 1 2026, 10:00 UTC

  test('displays in IST (UTC+5:30)', () => {
    const result = formatInTimeZone(utcTime, 'Asia/Kolkata');
    expect(result).toContain('3:30 PM'); // 10:00 UTC = 15:30 IST
  });

  test('displays in Eastern Time (UTC-4 in summer — EDT)', () => {
    const result = formatInTimeZone(utcTime, 'America/New_York');
    expect(result).toContain('6:00 AM'); // 10:00 UTC = 06:00 EDT
  });

  test('displays in Japan Standard Time (UTC+9, no DST)', () => {
    const result = formatInTimeZone(utcTime, 'Asia/Tokyo');
    expect(result).toContain('7:00 PM'); // 10:00 UTC = 19:00 JST
  });

  test('displays in Berlin (UTC+2 in summer — CEST)', () => {
    const result = formatInTimeZone(utcTime, 'Europe/Berlin');
    expect(result).toContain('12:00 PM'); // 10:00 UTC = 12:00 CEST
  });

  test('returns empty string for null/invalid input', () => {
    expect(formatInTimeZone(null, 'Asia/Kolkata')).toBe('');
    expect(formatInTimeZone('bad-date', 'Asia/Kolkata')).toBe('');
  });

  test('returns empty string for invalid timezone', () => {
    expect(formatInTimeZone(utcTime, 'Invalid/Zone')).toBe('');
  });
});

// ─── 3. DST Start/End Scenarios ───────────────────────────────────────────────

describe('DST transitions', () => {
  test('US Eastern Spring Forward: 2026-03-08 at 2:00 AM clocks forward to 3:00 AM', () => {
    // A meeting scheduled at 6:00 AM UTC on Mar 8 2026
    // Before spring forward (EST = UTC-5): would show 1:00 AM
    // After spring forward  (EDT = UTC-4): would show 2:00 AM
    // But this is 06:00 UTC which is after the DST change (02:00 local)
    const utc = '2026-03-08T07:00:00Z'; // 07:00 UTC → 03:00 EDT (post-forward)
    const result = formatInTimeZone(utc, 'America/New_York');
    expect(result).toContain('3:00 AM');
  });

  test('US Eastern Fall Back: same UTC time in November is an hour later local', () => {
    // Nov 1 2026 at 06:00 UTC → 1:00 AM EST (UTC-5, after fall back)
    const utc = '2026-11-01T06:00:00Z';
    const result = formatInTimeZone(utc, 'America/New_York');
    expect(result).toContain('1:00 AM');
  });

  test('Europe/London BST: UTC+1 in summer', () => {
    // Jul 1 2026 10:00 UTC → 11:00 BST
    const result = formatInTimeZone('2026-07-01T10:00:00Z', 'Europe/London');
    expect(result).toContain('11:00 AM');
  });

  test('IST never changes (no DST)', () => {
    const winter = formatInTimeZone('2026-01-01T04:30:00Z', 'Asia/Kolkata');
    const summer = formatInTimeZone('2026-07-01T04:30:00Z', 'Asia/Kolkata');
    // Both should be 10:00 AM IST
    expect(winter).toContain('10:00 AM');
    expect(summer).toContain('10:00 AM');
  });
});

// ─── 4. toLocalDateTimeInput — Edit Form Population ───────────────────────────

describe('toLocalDateTimeInput', () => {
  test('converts UTC ISO to datetime-local string in given timezone', () => {
    // 10:00 UTC → 15:30 IST
    const result = toLocalDateTimeInput('2026-07-01T10:00:00Z', 'Asia/Kolkata');
    expect(result).toBe('2026-07-01T15:30');
  });

  test('handles cross-date conversion (UTC midnight → previous day in western TZ)', () => {
    // 00:30 UTC → 2026-06-30T20:00 in New York (EDT = UTC-4)
    const result = toLocalDateTimeInput('2026-07-01T00:00:00Z', 'America/New_York');
    expect(result).toBe('2026-06-30T20:00');
  });

  test('returns empty string for null/invalid', () => {
    expect(toLocalDateTimeInput(null, 'Asia/Kolkata')).toBe('');
    expect(toLocalDateTimeInput('bad', 'Asia/Kolkata')).toBe('');
  });
});

// ─── 5. Multiple Attendee Timezones ───────────────────────────────────────────

describe('Multiple attendee timezone display', () => {
  // Single UTC meeting displayed to 4 attendees in different zones
  const meetingUtc = '2026-07-01T09:00:00Z'; // 9:00 AM UTC

  const expectations = [
    { tz: 'Asia/Kolkata',       label: 'IST',  expect: '2:30 PM'  }, // UTC+5:30
    { tz: 'America/New_York',   label: 'EDT',  expect: '5:00 AM'  }, // UTC-4
    { tz: 'Europe/Berlin',      label: 'CEST', expect: '11:00 AM' }, // UTC+2
    { tz: 'Asia/Tokyo',         label: 'JST',  expect: '6:00 PM'  }, // UTC+9
    { tz: 'America/Los_Angeles',label: 'PDT',  expect: '2:00 AM'  }, // UTC-7
  ];

  expectations.forEach(({ tz, label, expect: expectedTime }) => {
    test(`Attendee in ${label} (${tz}) sees ${expectedTime}`, () => {
      const result = formatInTimeZone(meetingUtc, tz);
      expect(result).toContain(expectedTime);
    });
  });
});

// ─── 6. No Double Conversion ──────────────────────────────────────────────────

describe('No double conversion', () => {
  test('parseApiDateTime(toUtcISOString(localInput)) returns the original UTC date', () => {
    // Simulate: organizer enters "2026-07-01T15:30" in IST browser
    // → toUtcISOString converts to UTC (10:00 UTC if browser is IST)
    // → backend returns "2026-07-01T10:00:00Z"
    // → parseApiDateTime parses it back to the same UTC timestamp
    const localInput = '2026-07-01T10:00'; // arbitrary local input string
    const utcIso = toUtcISOString(localInput);
    const parsed = parseApiDateTime(utcIso);
    expect(parsed.getTime()).toBe(new Date(localInput).getTime()); // same instant
  });

  test('Parsing an already-parsed result does not shift time', () => {
    const iso = '2026-07-01T10:00:00Z';
    const d1 = parseApiDateTime(iso);
    const d2 = parseApiDateTime(d1);
    expect(d1.getTime()).toBe(d2.getTime());
  });
});

// ─── 7. Cross-date Scenarios ──────────────────────────────────────────────────

describe('Cross-date scenarios', () => {
  test('Meeting ending past midnight in UTC remains on correct day in source TZ', () => {
    // 11:00 PM New York (EDT) = 03:00 UTC next day
    const utc = '2026-07-02T03:00:00Z';
    const result = formatInTimeZone(utc, 'America/New_York');
    expect(result).toContain('Jul 1'); // Should show July 1st, not 2nd
    expect(result).toContain('11:00 PM');
  });

  test('Meeting at 23:30 UTC shows next day in IST (UTC+5:30)', () => {
    const utc = '2026-07-01T23:30:00Z';
    const result = formatInTimeZone(utc, 'Asia/Kolkata');
    // 23:30 UTC + 5:30 = 05:00 next day IST
    expect(result).toContain('Jul 2');
    expect(result).toContain('5:00 AM');
  });
});

// ─── 8. Recurring Meeting DST Consistency ─────────────────────────────────────

describe('Recurring meetings across DST transitions', () => {
  // Weekly recurring meeting at 10:00 AM EST
  // Before DST: 10:00 AM EST = 15:00 UTC
  // After DST:  10:00 AM EDT = 14:00 UTC
  // The wall clock time stays the same; the UTC offset changes.
  // Teams behavior: keep wall-clock time, shift UTC storage

  test('10 AM New York in January (EST = UTC-5) shows 3:00 PM UTC', () => {
    const utc = '2026-01-07T15:00:00Z';
    const result = formatInTimeZone(utc, 'America/New_York');
    expect(result).toContain('10:00 AM');
  });

  test('10 AM New York in July (EDT = UTC-4) shows 2:00 PM UTC', () => {
    const utc = '2026-07-01T14:00:00Z';
    const result = formatInTimeZone(utc, 'America/New_York');
    expect(result).toContain('10:00 AM');
  });

  test('IST recurring meeting: UTC offset never changes', () => {
    // 10 AM IST is always UTC+5:30 = 04:30 UTC
    const january = formatInTimeZone('2026-01-07T04:30:00Z', 'Asia/Kolkata');
    const july    = formatInTimeZone('2026-07-01T04:30:00Z', 'Asia/Kolkata');
    expect(january).toContain('10:00 AM');
    expect(july).toContain('10:00 AM');
  });
});

// ─── 9. Edit / Reschedule Operation ───────────────────────────────────────────

describe('Edit / Reschedule round-trip', () => {
  test('UTC → local input → back to UTC produces same timestamp', () => {
    const originalUtc = '2026-07-01T10:00:00Z';
    // Simulate edit form populating with IST value
    const localInput = toLocalDateTimeInput(originalUtc, 'Asia/Kolkata');
    expect(localInput).toBe('2026-07-01T15:30');

    // Simulate user submitting the form without changes (browser is IST)
    // new Date("2026-07-01T15:30") in IST browser = 10:00 UTC
    const resubmittedUtc = toUtcISOString(localInput);

    // The UTC instant must be preserved
    expect(new Date(resubmittedUtc).getTime()).toBe(new Date(originalUtc).getTime());
  });
});
