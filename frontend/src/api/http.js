import axios from 'axios'

// A single Axios instance for all API calls.
//
//  - baseURL '/api' keeps every request same-origin, so the browser sends the
//    session cookie (JSESSIONID) automatically.
//  - withCredentials tells Axios to include cookies on the request.
//  - xsrfCookieName / xsrfHeaderName make Axios read the XSRF-TOKEN cookie and
//    echo it as the X-XSRF-TOKEN header on mutating requests, which is how the
//    backend's CSRF protection is satisfied.
const http = axios.create({
  baseURL: '/api',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN'
})

http.interceptors.response.use(
  (response) => response,
  (error) => Promise.reject(error)
)

export default http
