let token = sessionStorage.getItem('token')

export const getToken = () => token

export function setToken(value) {
  token = value
  if (value) sessionStorage.setItem('token', value)
  else sessionStorage.removeItem('token')
}

export async function api(path, method = 'GET', body, signal) {
  const res = await fetch('/api' + path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token && { Authorization: 'Bearer ' + token }),
    },
    body: body && JSON.stringify(body),
    signal,
  })
  if (res.status === 401 && token) {
    setToken(null)
    location.reload()
  }
  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { /* not JSON */ }
  if (!res.ok) throw new Error(data?.detail || `Request failed (${res.status})`)
  return data
}
