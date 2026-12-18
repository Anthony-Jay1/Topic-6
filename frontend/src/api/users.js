import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const listUsers = () => unwrap(http.get('/admin/users'))
export const getUser = (id) => unwrap(http.get(`/admin/users/${id}`))
export const createUser = (data) => unwrap(http.post('/admin/users', data))
export const updateUser = (id, data) => unwrap(http.put(`/admin/users/${id}`, data))
export const resetPassword = (id, newPassword) =>
  http.post(`/admin/users/${id}/reset-password`, { newPassword }).then((r) => r.data)
export const deleteUser = (id) => http.delete(`/admin/users/${id}`)
export const listRoles = () => unwrap(http.get('/admin/roles'))
