import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const listScores = (periodId) => unwrap(http.get('/scores', { params: { periodId } }))
export const upsertScore = (data) => unwrap(http.post('/scores', data))
export const myScores = () => unwrap(http.get('/scores/mine'))
