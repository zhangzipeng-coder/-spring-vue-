export async function streamSse(path, { method = 'POST', body = null, signal, onEvent }) {
  const token = localStorage.getItem('sg_token')
  const resp = await fetch('/api/v1' + path, {
    method,
    headers: {
      'Accept': 'text/event-stream',
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {})
    },
    body: body ? JSON.stringify(body) : undefined,
    signal
  })
  const contentType = resp.headers.get('content-type') || ''
  if (!resp.ok || !contentType.includes('text/event-stream')) {
    let payload = null
    try { payload = await resp.json() } catch (e) { /* ignore */ }
    const err = new Error(payload?.message || `请求失败（${resp.status}）`)
    err.code = payload?.code || 'NETWORK_ERROR'
    err.status = resp.status
    throw err
  }
  const reader = resp.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  const dispatch = block => {
    if (!block.trim()) return
    let event = 'message'
    const dataLines = []
    for (const rawLine of block.split('\n')) {
      const line = rawLine.replace(/\r$/, '')
      if (!line || line.startsWith(':')) continue
      if (line.startsWith('event:')) event = line.slice(6).trim()
      else if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart())
    }
    if (!dataLines.length) return
    const text = dataLines.join('\n')
    let data = text
    try { data = JSON.parse(text) } catch (e) { /* keep text */ }
    onEvent(event, data)
  }
  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n')
    let idx
    while ((idx = buffer.indexOf('\n\n')) !== -1) {
      const block = buffer.slice(0, idx)
      buffer = buffer.slice(idx + 2)
      dispatch(block)
    }
  }
  buffer += decoder.decode()
  if (buffer.trim()) dispatch(buffer)
}
