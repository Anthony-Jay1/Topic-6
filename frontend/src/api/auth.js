import http from './http'

/** Fetch the CSRF token. Side effect: the backend sets the XSRF-TOKEN cookie. */
export async function fetchCsrf() {
  await http.get('/auth/csrf')
}

/** Log in and return the current user (id, username, fullName, roles). */
export async function login(username, password) {
  const { data } = await http.post('/auth/login', { username, password })
  return data
}

/** Invalidate the server session and clear the cookies. */
export async function logout() {
  await http.post('/auth/logout')
}

/** Return the currently authenticated user, or throw a 401 if not logged in. */
export async function fetchMe() {
  const { data } = await http.get('/auth/me')
  return data
}
