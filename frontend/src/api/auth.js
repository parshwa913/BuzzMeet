import { post, get } from './client';

export function login(email, password) {
  return post('/auth/login', { email, password });
}

export function getMe() {
  return get('/auth/me');
}
