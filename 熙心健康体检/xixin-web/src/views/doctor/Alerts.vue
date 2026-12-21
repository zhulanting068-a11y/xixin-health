<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">危急值提醒</h2>
      <p class="page-desc">命中危急值规则与偏高/偏低的结果按危急优先置顶（FR-28 / BR-09）</p>
    </div>
    <el-card>
      <template #header>
        <div class="between">
          <span class="card-title">🔴 异常结果待处理列表</span>
          <el-tag type="danger" size="small">共 {{ alerts.length }} 条</el-tag>
        </div>
      </template>
      <el-table :data="alerts" v-loading="loading" size="small" stripe
                :row-class-name="rowClass">
        <el-table-column prop="recordId" label="体检号" width="180" />
        <el-table-column prop="itemName" label="项目" min-width="140" />
        <el-table-column label="结果值" min-width="130">
          <template #default="{ row }">{{ row.value }} {{ row.unit }}</template>
        </el-table-column>
        <el-table-column prop="flag" label="标识" width="100">
          <template #default="{ row }">
            <el-tag :type="row.flag==='危急'?'danger':(row.flag==='正常'?'success':'warning')" size="small">{{ row.flag }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkedAt" label="录入时间" width="180" />
        <el-table-column prop="status" label="记录状态" width="110" />
      </el-table>
      <el-empty v-if="!alerts.length && !loading" description="当前无异常提醒" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { doctorApi } from '../../api'

const alerts = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try { alerts.value = await doctorApi.criticalAlerts() }
  finally { loading.value = false }
}
function rowClass({ row }) { return row.flag === '危急' ? 'critical-row' : '' }
onMounted(load)
</script>

<style scoped>
.card-title { font-weight: 600; color: #0f766e; }
.between { display: flex; justify-content: space-between; align-items: center; }
:deep(.critical-row) { background: #fef2f2; }
</style>
