import request from '@/utils/request'

export function login(data) {
  return request.post('/auth/login', data)
}

export function sendEmailCode(data) {
  return request.post('/auth/email-code', data)
}

export function register(data) {
  return request.post('/auth/register', data)
}

export function getMe() {
  return request.get('/auth/me')
}

export function updateProfile(data) {
  return request.put('/auth/profile', data)
}

export function updatePassword(data) {
  return request.put('/auth/password', data)
}

export function sendResetPasswordCode(data) {
  return request.post('/auth/password/reset-code', data)
}

export function resetPassword(data) {
  return request.post('/auth/password/reset', data)
}

export function getMenus() {
  return request.get('/auth/menus')
}

export function logout() {
  return request.post('/auth/logout')
}
