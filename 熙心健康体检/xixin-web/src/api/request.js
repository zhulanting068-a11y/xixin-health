import axios from 'axios'
import { ElMessage } from 'element-plus'

// 统一请求封装：与后端 Result{code,message,data} 对齐；X-Token 注入；业务错误码统一提示
const http = axios.create({
  baseURL: '',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('xixin_token') || ''
  if (token) {
    config.headers['X-Token'] = token
  }
  return config
})

http.interceptors.response.use(
  (resp) => {
    const body = resp.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) return body.data
      if (body.code === 401) {
        localStorage.removeItem('xixin_token')
        localStorage.removeItem('xixin_user')
      }
      if (!resp.config.silent) ElMessage.error(body.message || body.msg || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (err) => {
    if (!err.config?.silent) ElMessage.error(err.response?.data?.message || err.message || '网络异常，请确认后端 8091 已启动')
    return Promise.reject(err)
  }
)

export default http
