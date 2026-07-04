import { get, post, put, del } from './client';

export function getRooms(params = {}) {
  const query = new URLSearchParams();
  if (params.locationId) query.append('locationId', params.locationId);
  if (params.buildingId) query.append('buildingId', params.buildingId);
  if (params.roomTypeId) query.append('roomTypeId', params.roomTypeId);
  if (params.capacity) query.append('capacity', params.capacity);
  if (params.status) query.append('status', params.status);
  if (params.isVideoRoom) query.append('isVideoRoom', params.isVideoRoom);
  const qs = query.toString();
  return get(`/rooms${qs ? '?' + qs : ''}`);
}

export function getRoom(roomId) {
  return get(`/rooms/${roomId}`);
}

export function createRoom(data) {
  return post('/rooms', data);
}

export function updateRoom(roomId, data) {
  return put(`/rooms/${roomId}`, data);
}

export function deleteRoom(roomId) {
  return del(`/rooms/${roomId}`);
}

export function getRoomAvailability(roomId, startUtc, endUtc) {
  return get(`/rooms/${roomId}/availability?startUtc=${encodeURIComponent(startUtc)}&endUtc=${encodeURIComponent(endUtc)}`);
}
