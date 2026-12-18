import http from './http'

const unwrap = (p) => p.then((r) => r.data)

export const listAttachments = (applicationId) =>
  unwrap(http.get(`/applications/${applicationId}/attachments`))

export const uploadAttachment = (applicationId, file) => {
  const form = new FormData()
  form.append('file', file)
  return unwrap(http.post(`/applications/${applicationId}/attachments`, form))
}

export const deleteAttachment = (applicationId, attachmentId) =>
  http.delete(`/applications/${applicationId}/attachments/${attachmentId}`)

/** Same-origin GET URL for downloading an attachment in a new tab. */
export const attachmentUrl = (applicationId, attachmentId) =>
  `/api/applications/${applicationId}/attachments/${attachmentId}`
