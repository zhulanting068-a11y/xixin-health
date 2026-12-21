<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">工作台</h2>
      <p class="page-desc">欢迎回来，{{ user.displayName }}。以下是系统实时概览。</p>
    </div>

    <el-row :gutter="16">
      <el-col :span="6" v-for="s in stats" :key="s.label">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-value">{{ s.value }}</div>
          <div class="stat-label">{{ s.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:18px">
      <el-col :span="14">
        <el-card>
          <template #header><span class="card-title">快捷入口</span></template>
          <el-row :gutter="12">
            <el-col :span="8" v-for="q in quick" :key="q.title">
              <el-button class="quick-btn" @click="$router.push(q.path)">
                <el-icon><component :is="q.icon" /></el-icon>
                <div>{{ q.title }}</div>
              </el-button>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card>
          <template #header><span class="card-title">系统信息</span></template>
          <el-descriptions :column="1" size="small" border>
            <el-descriptions-item label="服务地址">http://localhost:8091</el-descriptions-item>
            <el-descriptions-item label="技术栈">Vue3 + Vite + Element Plus + Pinia</el-descriptions-item>
            <el-descriptions-item label="后端">Spring Boot 2.7.18 / JDK 8</el-descriptions-item>
            <el-descriptions-item label="当前角色">{{ user.isAdmin ? '系统管理员' : '医生 / 护士' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:18px">
      <template #header><span class="card-title">危急值待处理（TOP 5）</span></template>
      <el-table :data="alerts" size="small" v-loading="loading">
        <el-table-column prop="patientName" label="患者" width="120" />
        <el-table-column prop="itemName" label="项目" />
        <el-table-column prop="value" label="结果值" width="120" />
        <el-table-column prop="flag" label="标识" width="100">
          <template #default="{ row }"><span class="text-danger">{{ row.flag }}</span></template>
        </el-table-column>
        <el-table-column prop="recordId" label="体检号" width="180" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminApi, doctorApi, authApi } from '../api'
import { useUserStore } from '../stores/user'
import { Calendar, Document, WarningFilled, ChatDotRound, TrendCharts, Files } from '@element-plus/icons-vue'

const router = useRouter()
const user = useUserStore()
const loading = ref(false)
const alerts = ref([])
const overview = ref({})

const stats = computed(() => [
  { label: '体检人次', value: overview.value.patients ?? '—' },
  { label: '预约单', value: overview.value.appointments ?? '—' },
  { label: '待体检', value: overview.value.waitingAppointments ?? '—' },
  { label: '已发布报告', value: overview.value.publishedReports ?? '—' }
])

const quick = computed(() => {
  const base = [
    { title: '到检登记', path: '/doctor/pending', icon: Calendar },
    { title: '体检记录', path: '/doctor/records', icon: Document },
    { title: '危急值提醒', path: '/doctor/alerts', icon: WarningFilled },
    { title: 'AI 助手', path: '/ai', icon: ChatDotRound }
  ]
  if (user.isAdmin) {
    base.push({ title: '业务统计', path: '/admin/statistics', icon: TrendCharts })
    base.push({ title: '基础数据', path: '/admin/base', icon: Files })
  }
  return base
})

async function load() {
  loading.value = true
  try {
    // 统计仅管理员有权访问；医生端用危急值列表 + me 信息
    if (user.isAdmin) {
      overview.value = await adminApi.statistics()
    } else {
      try { const me = await authApi.me(); overview.value = me || {} } catch { /* 忽略 */ }
    }
    const list = await doctorApi.criticalAlerts()
    alerts.value = (list || []).slice(0, 5)
  } catch (e) {
    // 医生端访问统计可能被拒，静默降级
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.card-title { font-weight: 600; color: #0f766e; }
.quick-btn { height: 72px; width: 100%; display: flex; flex-direction: column; gap: 6px; }
</style>
