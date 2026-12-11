import axios from 'axios'
import { ElMessage } from 'element-plus'

/** 统一请求封装：自动带 JWT，统一解析后端 Result<T>，统一错误提示。 */
const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 15000
})

service.interceptors.request.use(
  config => {
    const token = localStorage.getItem('base_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

service.interceptors.response.use(
  response => {
    const res = response.data
    if (res && res.code === 200) {
      // 直接把 data 交给业务层，业务层不用每层都写 res.data
      return res.data
    }
    const message = res?.message || '请求失败'
    ElMessage.error(message)
    if (res?.code === 401) {
      localStorage.removeItem('base_token')
      localStorage.removeItem('base_user')
      localStorage.removeItem('base_menus')
      window.location.href = '/login'
    }
    return Promise.reject(new Error(message))
  },
  error => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      localStorage.removeItem('base_token')
      localStorage.removeItem('base_user')
      localStorage.removeItem('base_menus')
      window.location.href = '/login'
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default service
