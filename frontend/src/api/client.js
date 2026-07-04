const BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const KEY_ALIASES = {
  Action: 'action',
  AssignmentId: 'assignmentId',
  AuditLogId: 'auditLogId',
  BuildingId: 'buildingId',
  BuildingName: 'buildingName',
  CancelledBy: 'cancelledBy',
  Capacity: 'capacity',
  Category: 'category',
  ChangedBy: 'changedBy',
  City: 'city',
  ConnectionLink: 'connectionLink',
  Country: 'country',
  CreatedAt: 'createdAt',
  CredentialActive: 'credentialActive',
  CredentialId: 'credentialId',
  Description: 'description',
  DialInInfo: 'dialInInfo',
  Email: 'email',
  EmployeeId: 'employeeId',
  EmployeeName: 'employeeName',
  EndUTC: 'endUtc',
  EntityId: 'entityId',
  EntityType: 'entityType',
  EquipmentId: 'equipmentId',
  EquipmentName: 'equipmentName',
  FirstName: 'firstName',
  Floor: 'floor',
  InviteSentAt: 'inviteSentAt',
  IsActive: 'isActive',
  IsPrimaryLocation: 'isPrimaryLocation',
  IsPrimaryRoom: 'isPrimaryRoom',
  IsRecurring: 'isRecurring',
  IsVideoEnabled: 'isVideoEnabled',
  IsVideoRoom: 'isVideoRoom',
  LastName: 'lastName',
  LocationId: 'locationId',
  MeetingAssignmentId: 'meetingAssignmentId',
  MeetingTitle: 'meetingTitle',
  Message: 'message',
  NewValues: 'newValues',
  NotificationId: 'notificationId',
  Notes: 'notes',
  OldValues: 'oldValues',
  OrganizerId: 'organizerId',
  OrganizerTimeZone: 'organizerTimeZone',
  OverriddenBy: 'overriddenBy',
  ParticipantId: 'participantId',
  PreviousAssignmentId: 'previousAssignmentId',
  Priority: 'priority',
  Quantity: 'quantity',
  RecurrencePattern: 'recurrencePattern',
  ResponseAt: 'responseAt',
  ResponseStatus: 'responseStatus',
  Responsibility: 'responsibility',
  RoleName: 'roleName',
  RoomCode: 'roomCode',
  RoomId: 'roomId',
  RoomName: 'roomName',
  RoomTypeId: 'roomTypeId',
  RoomTypeName: 'roomTypeName',
  SecondaryTimeZoneId: 'secondaryTimeZoneId',
  SecondaryTimeZoneName: 'secondaryTimeZoneName',
  SentAt: 'sentAt',
  StartUTC: 'startUtc',
  Status: 'status',
  TimeZoneId: 'timeZoneId',
  NotificationType: 'notificationType',
  Channel: 'channel',
  IPAddress: 'ipAddress',
  LogId: 'logId',
  Title: 'title',
  Type: 'type',
  UpdatedAt: 'updatedAt',
  VideoReservationId: 'videoReservationId',
  VideoTitle: 'videoTitle',
};

function getToken() {
  return localStorage.getItem('buzzmeet_token');
}

export async function apiRequest(endpoint, options = {}) {
  const token = getToken();
  const headers = { ...options.headers };
  if (options.body !== undefined && !(options.body instanceof FormData)) {
    headers['Content-Type'] = headers['Content-Type'] || 'application/json';
  }
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  if (response.status === 401) {
    localStorage.removeItem('buzzmeet_token');
    localStorage.removeItem('buzzmeet_user');
    window.location.href = '/login';
    throw new Error('Unauthorized');
  }

  if (!response.ok) {
    const error = await readResponseBody(response);
    throw new Error(error?.message || error?.error || response.statusText || `Request failed with status ${response.status}`);
  }

  if (response.status === 204) return null;
  return readResponseBody(response);
}

export function get(endpoint) {
  return apiRequest(endpoint, { method: 'GET' });
}

export function post(endpoint, body = undefined) {
  return apiRequest(endpoint, { method: 'POST', body: body === undefined ? undefined : JSON.stringify(body) });
}

export function put(endpoint, body) {
  return apiRequest(endpoint, { method: 'PUT', body: JSON.stringify(body) });
}

export function del(endpoint) {
  return apiRequest(endpoint, { method: 'DELETE' });
}

export function buildQuery(params = {}) {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.append(key, value);
    }
  });
  const qs = query.toString();
  return qs ? `?${qs}` : '';
}

export function formatUtcParam(value) {
  if (!value) return value;
  const date = value instanceof Date ? value : parseApiDateTime(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toISOString();
}

/**
 * Parse a UTC datetime value returned by the API.
 * The backend now sends ISO UTC strings like "2026-07-01T10:00:00Z".
 * If a legacy bare string (yyyy-MM-dd HH:mm:ss) is received it is treated as UTC.
 */
export function parseApiDateTime(value) {
  if (!value) return new Date(NaN);
  if (value instanceof Date) return value;
  if (typeof value !== 'string') return new Date(value);

  const trimmed = value.trim();

  // Already has timezone info (Z, +00:00, etc.) — parse directly
  if (trimmed.endsWith('Z') || /[+-]\d{2}:\d{2}$/.test(trimmed)) {
    return new Date(trimmed);
  }

  // Legacy bare datetime from DB (yyyy-MM-dd HH:mm:ss) — treat as UTC
  if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(trimmed)) {
    return new Date(trimmed.replace(' ', 'T') + 'Z');
  }

  // ISO local datetime without offset — treat as UTC (last resort)
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(trimmed)) {
    return new Date(trimmed + 'Z');
  }

  return new Date(trimmed);
}

/**
 * Convert a value to a UTC ISO string suitable for sending to the backend.
 * When value comes from a <input type="datetime-local">, it is already local time —
 * new Date("2026-07-01T10:00") interprets it as local time and .toISOString() gives UTC.
 */
export function toUtcISOString(value) {
  if (!value) return value;
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toISOString(); // always 'Z' suffix
}

export function getBrowserTimeZone() {
  return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
}

/**
 * Format a UTC date value for display in a specific IANA timezone.
 * value: UTC ISO string or Date object returned from parseApiDateTime.
 * timeZone: IANA timezone string (e.g. "Asia/Kolkata", "America/New_York").
 * DST is handled automatically by Intl.DateTimeFormat.
 */
export function formatInTimeZone(value, timeZone, options = {}) {
  if (!value) return '';
  const date = parseApiDateTime(value);
  if (Number.isNaN(date.getTime())) return '';
  try {
    const formatOptions = {
      timeZone,
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    };
    Object.keys(options).forEach(key => {
      if (options[key] !== undefined) {
        formatOptions[key] = options[key];
      }
    });
    return new Intl.DateTimeFormat(undefined, formatOptions).format(date);
  } catch (e) {
    return '';
  }
}

/**
 * Format a UTC datetime as the value needed for an <input type="datetime-local">
 * in a given IANA timezone (so the organizer sees their own local time when editing).
 */
export function toLocalDateTimeInput(value, timeZone) {
  if (!value) return '';
  const date = parseApiDateTime(value);
  if (Number.isNaN(date.getTime())) return '';
  try {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: timeZone || getBrowserTimeZone(),
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit', hour12: false,
    }).formatToParts(date);
    const get = type => parts.find(p => p.type === type)?.value ?? '00';
    const hr = get('hour') === '24' ? '00' : get('hour');
    return `${get('year')}-${get('month')}-${get('day')}T${hr}:${get('minute')}`;
  } catch (e) {
    return '';
  }
}

async function readResponseBody(response) {
  const text = await response.text();
  if (!text) return null;
  const contentType = response.headers.get('content-type') || '';
  if (!contentType.includes('application/json')) return text;
  return normalizeKeys(JSON.parse(text));
}

function normalizeKeys(value) {
  if (Array.isArray(value)) return value.map(normalizeKeys);
  if (!value || typeof value !== 'object') return value;
  return Object.fromEntries(
    Object.entries(value).map(([key, item]) => [KEY_ALIASES[key] || key, normalizeKeys(item)])
  );
}
