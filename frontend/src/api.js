// 统一请求封装：自动携带 JWT，统一解析 {code,message,data}
const BASE = '/api'

export async function request(path, options = {}) {
  const token = localStorage.getItem('token')
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) }
  if (token) headers['Authorization'] = 'Bearer ' + token

  let resp
  try {
    resp = await fetch(BASE + path, { ...options, headers })
  } catch (e) {
    throw new Error('无法连接后端，请确认 Spring Boot 已启动（:8080）')
  }
  let body
  try { body = await resp.json() } catch (e) { body = { code: resp.status, message: resp.statusText } }
  if (!resp.ok || (body.code && body.code !== 200)) {
    const err = new Error(body.message || '请求失败')
    err.code = body.code || resp.status
    throw err
  }
  return body.data
}

export const get = (p) => request(p)
export const post = (p, data) => request(p, { method: 'POST', body: JSON.stringify(data || {}) })
export const put = (p, data) => request(p, { method: 'PUT', body: JSON.stringify(data || {}) })
export const del = (p) => request(p, { method: 'DELETE' })
