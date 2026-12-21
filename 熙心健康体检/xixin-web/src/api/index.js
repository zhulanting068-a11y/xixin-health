import http from './request'

// 鉴权（医生端与系统管理属于同一套「东软体检报告管理系统」，登录时自动识别身份）
export const authApi = {
  doctorLogin: (username, password, config) => http.post('/api/auth/doctor/login', { username, password }, config),
  adminLogin: (username, password) => http.post('/api/auth/admin/login', { username, password }),
  patientLogin: (code, patientId) => http.post('/api/auth/patient/login', { code, patientId }),
  me: () => http.get('/api/auth/me'),
  logout: () => http.post('/api/auth/logout')
}

// 医生端
export const doctorApi = {
  pending: () => http.get('/api/doctor/pending-appointments'),
  checkIn: (appointmentId) => http.post('/api/doctor/check-in', { appointmentId }),
  records: (params) => http.get('/api/doctor/records', { params }),
  record: (id) => http.get(`/api/doctor/records/${id}`),
  saveResult: (data) => http.post('/api/doctor/results', data),
  deptSummary: (data) => http.post('/api/doctor/dept-summary', data),
  summary: (id) => http.get(`/api/doctor/summary/${id}`),
  conclusion: (data) => http.post('/api/doctor/conclusion', data),
  audit: (data) => http.post('/api/doctor/audit', data),
  publish: (recordId) => http.post('/api/doctor/publish', { recordId }),
  withdraw: (reportId, reason) => http.post(`/api/doctor/reports/${reportId}/withdraw`, { reason }),
  printReport: (reportId) => http.post(`/api/doctor/reports/${reportId}/print`),
  criticalAlerts: () => http.get('/api/doctor/critical-alerts'),
  reportText: (reportId) => http.get(`/api/doctor/reports/${reportId}/text`),
  payments: (params) => http.get('/api/doctor/payments', { params })
}

// 系统管理（东软体检报告管理系统内的模块）
export const adminApi = {
  statistics: () => http.get('/api/admin/statistics'),
  baseData: () => http.get('/api/admin/base-data'),
  addPackage: (data) => http.post('/api/admin/packages', data),
  accounts: () => http.get('/api/admin/accounts'),
  logs: () => http.get('/api/admin/logs')
}

// 患者端（用于管理端预览套餐/号源）
export const patientApi = {
  packages: (params) => http.get('/api/patient/packages', { params }),
  packageDetail: (id) => http.get(`/api/patient/packages/${id}`),
  slots: (days = 14) => http.get('/api/patient/slots', { params: { days } })
}

// AI 助手
export const aiApi = {
  status: () => http.get('/api/ai/status'),
  chat: (data) => http.post('/api/ai/chat', data),
  history: (sessionId) => http.get('/api/ai/history', { params: { sessionId } })
}

// 支付
export const payApi = {
  create: (appointmentId) => http.post('/api/payment/create', { appointmentId }),
  pay: (paymentId, method) => http.post('/api/payment/pay', { paymentId, method }),
  detail: (id) => http.get(`/api/payment/${id}`),
  list: (params) => http.get('/api/payment/list', { params })
}
