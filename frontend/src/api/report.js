import http from './http'

export const statistics = (periodId) =>
  http.get('/statistics', { params: { periodId } }).then((r) => r.data)

export const exportScores = (periodId) =>
  http
    .get('/export/scores', { params: { periodId }, responseType: 'blob' })
    .then((r) => r.data)
