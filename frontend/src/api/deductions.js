import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const listDeductions = (params = {}) => unwrap(http.get('/deductions', { params }))
export const createDeduction = (data) => unwrap(http.post('/deductions', data))
export const decideDeduction = (id, decision) =>
  unwrap(http.post(`/deductions/${id}/decision`, { decision }))
export const myDeductions = () => unwrap(http.get('/deductions/mine'))
