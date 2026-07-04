import { get } from './client';

export function getNotifications(employeeId) {
  const query = employeeId ? `?employeeId=${employeeId}` : '';
  return get(`/notifications${query}`);
}

export function getAuditLogs(params = {}) {
  const query = new URLSearchParams();
  if (params.entityType) query.append('entityType', params.entityType);
  if (params.entityId) query.append('entityId', params.entityId);
  if (params.employeeName) query.append('employeeName', params.employeeName);
  if (params.role) query.append('role', params.role);
  if (params.startDate) query.append('startDate', params.startDate);
  if (params.endDate) query.append('endDate', params.endDate);
  const qs = query.toString();
  return get(`/audit-logs${qs ? '?' + qs : ''}`);
}
