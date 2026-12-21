<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">操作日志</h2>
      <p class="page-desc">登录、预约、审核、发布、撤销与支付等关键操作留痕（安全审计）</p>
    </div>
    <el-card>
      <template #header>
        <div class="between">
          <span class="card-title">审计日志（{{ logs.length }} 条）</span>
          <el-input v-model="keyword" placeholder="搜索操作 / 对象 / 操作人" clearable style="width:280px" />
        </div>
      </template>
      <el-table :data="filtered" size="small" stripe max-height="560">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="action" label="操作" width="130">
          <template #default="{row}"><el-tag size="small" effect="plain">{{ row.action }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="target" label="对象" width="130" />
        <el-table-column prop="detail" label="详情" min-width="240" show-overflow-tooltip />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { adminApi } from '../../api'

const logs = ref([])
const keyword = ref('')
const filtered = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return logs.value
  return logs.value.filter(l =>
    [l.operator, l.action, l.target, l.detail].some(v => (v || '').toLowerCase().includes(k)))
})
onMounted(async () => { logs.value = await adminApi.logs() })
</script>

<style scoped>
.between { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-weight: 600; color: #0f766e; }
</style>
