import axios from 'axios'

const http = axios.create({ baseURL: '/api/v1', timeout: 30000 })

http.interceptors.request.use(config => {
  const token = localStorage.getItem('sg_token')
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})

http.interceptors.response.use(
  res => {
    const body = res.data
    if (body && body.code === 'OK') return body.data
    const err = new Error(body?.message || '请求失败')
    err.code = body?.code
    err.data = body?.data
    return Promise.reject(err)
  },
  error => {
    const resp = error.response
    const body = resp?.data || {}
    const err = new Error(body.message || (resp ? `请求失败（${resp.status}）` : '网络异常，请检查后端服务是否启动'))
    err.code = body.code || 'NETWORK_ERROR'
    err.status = resp?.status
    err.data = body.data
    err.retryAfter = resp?.headers?.['retry-after']
    if (resp?.status === 401 && !String(error.config?.url || '').startsWith('/auth/')) {
      localStorage.removeItem('sg_token')
      localStorage.removeItem('sg_user')
      const cur = window.location.pathname + window.location.search
      if (!cur.startsWith('/login') && !cur.startsWith('/register')) {
        window.location.href = '/login?redirect=' + encodeURIComponent(cur)
      }
    }
    return Promise.reject(err)
  }
)

export default http
