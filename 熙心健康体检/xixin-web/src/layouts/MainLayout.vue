<template>
  <el-container class="layout">
    <el-aside width="230px" class="aside">
      <div class="brand">
        <span class="brand-logo">🏥</span>
        <div>
          <div class="brand-name">东软体检报告管理系统</div>
          <div class="brand-sub">熙心健康体检中心 · 医生</div>
        </div>
      </div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#0f2d2b"
        text-color="#c7d5d4"
        active-text-color="#5eead4"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataBoard /></el-icon><span>工作台</span>
        </el-menu-item>

        <el-menu-item v-if="user.isDoctor || user.isAdmin" index="/doctor/pending">
          <el-icon><Calendar /></el-icon><span>到检登记</span>
        </el-menu-item>
        <el-menu-item v-if="user.isDoctor || user.isAdmin" index="/doctor/records">
          <el-icon><Document /></el-icon><span>体检记录 / 总检</span>
        </el-menu-item>
        <el-menu-item v-if="user.isDoctor || user.isAdmin" index="/doctor/alerts">
          <el-icon><WarningFilled /></el-icon><span>危急值提醒</span>
        </el-menu-item>

        <el-menu-item-group v-if="user.isAdmin" title="系统管理">
          <el-menu-item index="/admin/statistics">
            <el-icon><TrendCharts /></el-icon><span>业务统计</span>
          </el-menu-item>
          <el-menu-item index="/admin/base">
            <el-icon><Files /></el-icon><span>基础数据</span>
          </el-menu-item>
          <el-menu-item index="/admin/accounts">
            <el-icon><UserFilled /></el-icon><span>账号权限</span>
          </el-menu-item>
          <el-menu-item index="/admin/logs">
            <el-icon><Notebook /></el-icon><span>操作日志</span>
          </el-menu-item>
        </el-menu-item-group>

        <el-divider class="menu-divider" />
        <el-menu-item index="/ai">
          <el-icon><ChatDotRound /></el-icon><span>AI 助手</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">
          <el-icon><House /></el-icon>
          <span> / {{ route.meta.title || '工作台' }}</span>
        </div>
        <div class="header-right">
          <el-tag type="success" size="small" effect="dark">
            {{ user.isAdmin ? '医生 · 系统管理' : '医生' }}
          </el-tag>
          <span class="username">{{ user.displayName }}</span>
          <el-button type="danger" size="small" plain @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '../stores/user'
import { authApi } from '../api'
import {
  DataBoard, Calendar, Document, WarningFilled, TrendCharts, Files,
  UserFilled, Notebook, ChatDotRound, House
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

async function logout() {
  try {
    await ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' })
  } catch { return }
  try { await authApi.logout() } catch { /* 忽略 */ }
  user.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #0f2d2b; overflow-y: auto; }
.brand { display: flex; align-items: center; gap: 10px; padding: 18px 16px; border-bottom: 1px solid rgba(255,255,255,.08); }
.brand-logo { font-size: 30px; }
.brand-name { color: #fff; font-size: 14px; font-weight: 700; white-space: nowrap; }
.brand-sub { color: #94a3b8; font-size: 11px; margin-top: 2px; white-space: nowrap; }
.menu-divider { margin: 8px 12px; border-color: rgba(255,255,255,.1); }
:deep(.el-menu-item-group__title) { color: #5eead4; font-size: 12px; letter-spacing: 1px; }
.header { background: #fff; display: flex; align-items: center; justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0,0,0,.06); }
.crumb { color: #64748b; display: flex; align-items: center; gap: 6px; font-size: 14px; }
.header-right { display: flex; align-items: center; gap: 14px; }
.username { color: #334155; font-weight: 600; font-size: 14px; }
.main { padding: 0; overflow-y: auto; }
.el-menu { border-right: none; }
</style>
