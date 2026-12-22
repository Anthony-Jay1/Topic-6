import http from './http'

const unwrap = (p) => p.then((r) => r.data)

// majors
export const listMajors = () => unwrap(http.get('/admin/majors'))
export const listAllMajors = () => unwrap(http.get('/majors'))
export const createMajor = (data) => unwrap(http.post('/admin/majors', data))
export const updateMajor = (id, data) => unwrap(http.put(`/admin/majors/${id}`, data))
export const deleteMajor = (id) => http.delete(`/admin/majors/${id}`)

// classes
export const listClasses = () => unwrap(http.get('/admin/classes'))
export const createClass = (data) => unwrap(http.post('/admin/classes', data))
export const updateClass = (id, data) => unwrap(http.put(`/admin/classes/${id}`, data))
export const deleteClass = (id) => http.delete(`/admin/classes/${id}`)

// students
export const listStudents = () => unwrap(http.get('/admin/students'))
export const createStudent = (data) => unwrap(http.post('/admin/students', data))
export const updateStudent = (userId, data) => unwrap(http.put(`/admin/students/${userId}`, data))
export const deleteStudent = (userId) => http.delete(`/admin/students/${userId}`)

// class representatives
export const listRepresentatives = () => unwrap(http.get('/admin/representatives'))
export const assignRepresentative = (data) => unwrap(http.post('/admin/representatives', data))
export const removeRepresentative = (userId) => http.delete(`/admin/representatives/${userId}`)

// advisors
export const listAdvisors = () => unwrap(http.get('/admin/advisors'))
export const assignAdvisor = (data) => unwrap(http.post('/admin/advisors', data))
export const removeAdvisor = (advisorId, classId) => http.delete(`/admin/advisors/${advisorId}/${classId}`)

// my organisation (self-service)
export const myClasses = () => unwrap(http.get('/org/my-classes'))
export const myProfile = () => unwrap(http.get('/org/my-profile'))

// scoped student lookup (advisor/rep/admin) for score & deduction pickers
export const listScopedStudents = () => unwrap(http.get('/students'))
