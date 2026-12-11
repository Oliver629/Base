import request from '@/utils/request'

/** 上传文件，后端返回 /uploads/xxx，展示时前面拼 VITE_API_BASE。 */
export function uploadFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/files/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function fileUrl(url) {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  return (import.meta.env.VITE_API_BASE || '/api') + url
}
