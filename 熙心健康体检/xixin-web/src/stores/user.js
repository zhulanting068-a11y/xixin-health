import { defineStore } from 'pinia'

// 登录态：东软体检报告管理系统（医生端 + 系统管理同一套系统），token 按身份隔离（doctor:/admin: 前缀）
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('xixin_token') || '',
    user: JSON.parse(localStorage.getItem('xixin_user') || 'null'),
    role: localStorage.getItem('xixin_role') || ''
  }),
  getters: {
    isLogin: (s) => !!s.token,
    displayName: (s) => (s.user && (s.user.name || s.user.username)) || '未登录',
    isDoctor: (s) => s.role === 'doctor',
    isAdmin: (s) => s.role === 'admin'
  },
  actions: {
    setLogin(token, user, role) {
      this.token = token
      this.user = user
      this.role = role
      localStorage.setItem('xixin_token', token)
      localStorage.setItem('xixin_user', JSON.stringify(user))
      localStorage.setItem('xixin_role', role)
    },
    logout() {
      this.token = ''
      this.user = null
      this.role = ''
      localStorage.removeItem('xixin_token')
      localStorage.removeItem('xixin_user')
      localStorage.removeItem('xixin_role')
    }
  }
})
