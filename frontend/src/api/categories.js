import http from './http'

const unwrap = (p) => p.then((r) => r.data)

// admin
export const listCategories = () => unwrap(http.get('/admin/categories'))
export const createCategory = (data) => unwrap(http.post('/admin/categories', data))
export const updateCategory = (id, data) => unwrap(http.put(`/admin/categories/${id}`, data))
export const deleteCategory = (id) => http.delete(`/admin/categories/${id}`)
export const listRules = () => unwrap(http.get('/admin/rules'))
export const createRule = (data) => unwrap(http.post('/admin/rules', data))
export const updateRule = (id, data) => unwrap(http.put(`/admin/rules/${id}`, data))
export const deleteRule = (id) => http.delete(`/admin/rules/${id}`)

// read-only for everyone
export const listActiveCategories = () => unwrap(http.get('/categories'))
export const listActiveRules = (categoryId) => unwrap(http.get(`/categories/${categoryId}/rules`))
