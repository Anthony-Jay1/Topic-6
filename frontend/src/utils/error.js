import { ElMessage } from 'element-plus'

/**
 * Extract a human-readable message from an Axios error.
 * The backend returns either {status, error, message} or, for validation
 * failures, a flat map of {field: message}.
 */
export function errorMessage(e) {
  const data = e?.response?.data
  if (data && typeof data === 'object' && !Array.isArray(data)) {
    if (data.message) return data.message
    const first = Object.values(data)[0]
    if (first) return first
  }
  return e?.message || 'Request failed'
}

/** Show the error as an Element Plus toast and return the message. */
export function showError(e) {
  const msg = errorMessage(e)
  ElMessage.error(msg)
  return msg
}

/** Format a status string like PENDING_FIRST_REVIEW into a readable label. */
export function statusLabel(status) {
  return (status || '').split('_').map((w) => w[0] + w.slice(1).toLowerCase()).join(' ')
}
