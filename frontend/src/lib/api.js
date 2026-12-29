const UNREACHABLE = 'Can’t reach the server. Check that the backend is running, then try again.'

let signedOut = () => {}
// Runs whenever the backend says nobody is signed in any more.
export const onSignedOut = (handler) => { signedOut = handler }

// The backend refuses changes without this, so other sites can't make them for you.
const csrfToken = () => document.cookie.match(/(?:^|; )HRM_CSRF=([^;]*)/)?.[1] ?? ''

// Calls the backend. Throws an Error with a message that can be shown as it is.
export async function api(path, method = 'GET', body, signal) {
  let response
  try {
    response = await fetch(`/api/${path}`, {
      method,
      signal,
      headers: {
        ...(method !== 'GET' && { 'X-XSRF-TOKEN': csrfToken() }),
        ...(body && { 'Content-Type': 'application/json' }),
      },
      body: body && JSON.stringify(body),
    })
  } catch {
    throw new Error(UNREACHABLE)
  }
  if (response.status === 204) return null
  const data = await response.json().catch(() => null)
  if (response.ok && data) return data
  if (response.status === 401) signedOut()
  // The development server answers for the backend, without a message, when it isn't running.
  throw new Error(data?.message ?? UNREACHABLE)
}

// Saves a file the backend makes, such as a report on everyone.
export async function download(path, name) {
  const response = await fetch(`/api/${path}`).catch(() => { throw new Error(UNREACHABLE) })
  if (response.status === 401) signedOut()
  if (!response.ok) throw new Error((await response.json().catch(() => null))?.message ?? UNREACHABLE)
  const url = URL.createObjectURL(await response.blob())
  const link = document.createElement('a')
  link.href = url
  link.download = name
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
