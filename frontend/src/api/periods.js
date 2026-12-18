import http from './http'

export const openPeriods = () => http.get('/periods/open').then((r) => r.data)
