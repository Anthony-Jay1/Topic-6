import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const ranking = (periodId) => unwrap(http.get('/ranking', { params: { periodId } }))
export const majorRanking = (majorId, periodId) =>
  unwrap(http.get('/ranking/major', { params: { majorId, periodId } }))
export const myRanking = (periodId) => unwrap(http.get('/ranking/mine', { params: { periodId } }))
