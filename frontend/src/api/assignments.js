import { get, post, put } from './client';

export function getAssignments(params = {}) {
  const query = new URLSearchParams();
  if (params.organizerId) query.append('organizerId', params.organizerId);
  if (params.participantEmployeeId) query.append('participantEmployeeId', params.participantEmployeeId);
  if (params.status) query.append('status', params.status);
  if (params.locationId) query.append('locationId', params.locationId);
  if (params.roomId) query.append('roomId', params.roomId);
  if (params.fromUtc) query.append('fromUtc', params.fromUtc);
  if (params.toUtc) query.append('toUtc', params.toUtc);
  if (params.priority) query.append('priority', params.priority);
  const qs = query.toString();
  return get(`/assignments${qs ? '?' + qs : ''}`);
}

export function getAssignment(assignmentId) {
  return get(`/assignments/${assignmentId}`);
}

export function createAssignment(data) {
  return post('/assignments', data);
}

export function updateAssignment(assignmentId, data) {
  return put(`/assignments/${assignmentId}`, data);
}

export function cancelAssignment(assignmentId, reason) {
  return post(`/assignments/${assignmentId}/cancel`, { reason });
}

export function overrideAssignment(assignmentId, data) {
  return post(`/assignments/${assignmentId}/override`, data);
}

// Room assignments
export function getRoomAssignments(params = {}) {
  const query = new URLSearchParams();
  if (params.roomId) query.append('roomId', params.roomId);
  if (params.locationId) query.append('locationId', params.locationId);
  if (params.status) query.append('status', params.status);
  if (params.fromUtc) query.append('fromUtc', params.fromUtc);
  if (params.toUtc) query.append('toUtc', params.toUtc);
  const qs = query.toString();
  return get(`/room-assignments${qs ? '?' + qs : ''}`);
}

export function getAssignmentRoomAssignments(assignmentId) {
  return get(`/assignments/${assignmentId}/room-assignments`);
}

export function addRoomToAssignment(assignmentId, data) {
  return post(`/assignments/${assignmentId}/room-assignments`, data);
}

export function updateRoomAssignment(meetingAssignmentId, data) {
  return put(`/room-assignments/${meetingAssignmentId}`, data);
}

// Video reservations
export function getVideoReservations(assignmentId) {
  return get(`/assignments/${assignmentId}/video-reservations`);
}

export function addVideoReservation(assignmentId, data) {
  return post(`/assignments/${assignmentId}/video-reservations`, data);
}

export function getVideoReservation(videoReservationId) {
  return get(`/video-reservations/${videoReservationId}`);
}

export function updateVideoReservation(videoReservationId, data) {
  return put(`/video-reservations/${videoReservationId}`, data);
}
