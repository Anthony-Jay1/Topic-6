import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const listMine = () => unwrap(http.get('/applications/mine'))
export const getApplication = (id) => unwrap(http.get(`/applications/${id}`))
export const createApplication = (data) => unwrap(http.post('/applications', data))
export const updateApplication = (id, data) => unwrap(http.put(`/applications/${id}`, data))
export const submitApplication = (id) => unwrap(http.post(`/applications/${id}/submit`))
export const deleteApplication = (id) => http.delete(`/applications/${id}`)
