import { get, post, put } from './client';

export function getLocations() {
  return get('/locations');
}

export function getBuildings(locationId) {
  const query = locationId ? `?locationId=${locationId}` : '';
  return get(`/buildings${query}`);
}

export function getRoomTypes() {
  return get('/room-types');
}

export function getTimeZones() {
  return get('/time-zones');
}

export function getEmployees(params = {}) {
  const query = new URLSearchParams();
  if (params.locationId) query.append('locationId', params.locationId);
  if (params.title) query.append('title', params.title);
  const qs = query.toString();
  return get(`/employees${qs ? '?' + qs : ''}`);
}

export function getEmployeesAvailability(startUtc, endUtc) {
  const query = new URLSearchParams();
  if (startUtc) query.append('startUtc', startUtc);
  if (endUtc) query.append('endUtc', endUtc);
  const qs = query.toString();
  return get(`/employees/availability${qs ? '?' + qs : ''}`);
}

export function getRoles() {
  return get('/roles');
}

export function getEmployeesWithRoles() {
  return get('/employees/with-roles');
}

export function updateEmployeeRole(employeeId, roleId) {
  return put(`/employees/${employeeId}/role`, { roleId });
}

export function createEmployee(data) {
  return post('/employees', data);
}
