export async function api(path, body) {
  const res = await fetch('/api' + path, body && {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body)
  })
  const text = await res.text()
  if (!res.ok) throw new Error(text ? JSON.parse(text).message : 'Cannot reach the backend')
  return JSON.parse(text)
}
