const UNREACHABLE = 'Can’t reach the server. Check that the backend is running, then try again.'

// Calls the backend. Throws an Error with a message that can be shown as it is.
export async function api(path, method = 'GET', body) {
  let response
  try {
    response = await fetch(`/api/${path}`, {
      method,
      headers: body && { 'Content-Type': 'application/json' },
      body: body && JSON.stringify(body),
    })
  } catch {
    throw new Error(UNREACHABLE)
  }
  if (response.status === 204) return null
  const data = await response.json().catch(() => null)
  if (response.ok && data) return data
  // The development server answers for the backend, without a message, when it isn't running.
  throw new Error(data?.message ?? UNREACHABLE)
}
