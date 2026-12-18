import { reactive } from 'vue'

// Lightweight in-memory authentication state. The server is the source of
// truth: on first navigation the router calls GET /api/auth/me to restore the
// session, and this object just holds the result for the rest of the SPA.
export const authState = reactive({
  user: null,
  initialized: false
})
