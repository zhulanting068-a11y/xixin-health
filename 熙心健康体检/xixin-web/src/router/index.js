import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '工作台' } },
      // 医生工作台
      { path: 'doctor/pending', name: 'doctorPending', component: () => import('../views/doctor/Pending.vue'), meta: { title: '到检登记', role: 'doctor' } },
      { path: 'doctor/records', name: 'doctorRecords', component: () => import('../views/doctor/Records.vue'), meta: { title: '体检记录', role: 'doctor' } },
      { path: 'doctor/alerts', name: 'doctorAlerts', component: () => import('../views/doctor/Alerts.vue'), meta: { title: '危急值提醒', role: 'doctor' } },
      // 系统管理（同一套东软体检报告管理系统内的模块）
      { path: 'admin/statistics', name: 'adminStatistics', component: () => import('../views/admin/Statistics.vue'), meta: { title: '业务统计', role: 'admin' } },
      { path: 'admin/base', name: 'adminBase', component: () => import('../views/admin/BaseData.vue'), meta: { title: '基础数据', role: 'admin' } },
      { path: 'admin/accounts', name: 'adminAccounts', component: () => import('../views/admin/Accounts.vue'), meta: { title: '账号权限', role: 'admin' } },
      { path: 'admin/logs', name: 'adminLogs', component: () => import('../views/admin/Logs.vue'), meta: { title: '操作日志', role: 'admin' } },
      // 通用
      { path: 'ai', name: 'ai', component: () => import('../views/AiAssistant.vue'), meta: { title: 'AI 助手' } }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const user = useUserStore()
  if (to.path !== '/login' && !user.isLogin) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }
  if (to.path === '/login' && user.isLogin) {
    return next({ path: '/dashboard' })
  }
  next()
})

export default router
