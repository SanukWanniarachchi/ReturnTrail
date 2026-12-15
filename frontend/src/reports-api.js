export async function request(path, { json, token, ...options } = {}) {
  const headers = new Headers(options.headers)
  if (json) headers.set('Content-Type', 'application/json')
  if (token) headers.set('Authorization', 'Bearer ' + token)
  const response = await fetch(path, {
    ...options,
    headers,
    body: json ? JSON.stringify(json) : options.body,
  })
  if (response.ok) return response.json()

  const body = await response.json().catch(() => ({}))
  const message = Object.values(body.fieldErrors ?? {})[0] ?? body.message
  const error = new Error(message || 'Request failed. Please try again.')
  error.status = response.status
  throw error
}
