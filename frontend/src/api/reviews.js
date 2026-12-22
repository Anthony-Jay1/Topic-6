import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const firstTierQueue = () => unwrap(http.get('/reviews/first-tier'))
export const firstTierReview = (applicationId, data) =>
  unwrap(http.post(`/reviews/${applicationId}/first-tier`, data))
export const secondTierQueue = () => unwrap(http.get('/reviews/second-tier'))
export const secondTierReview = (applicationId, data) =>
  unwrap(http.post(`/reviews/${applicationId}/second-tier`, data))
export const batchSecondTierReview = (items) =>
  unwrap(http.post('/reviews/second-tier/batch', { items }))
export const reviewHistory = (applicationId) =>
  unwrap(http.get(`/applications/${applicationId}/reviews`))
export const timeline = (applicationId) =>
  unwrap(http.get(`/applications/${applicationId}/timeline`))
