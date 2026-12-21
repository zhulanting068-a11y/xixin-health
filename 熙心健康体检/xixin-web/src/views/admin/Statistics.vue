<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">业务统计</h2>
      <p class="page-desc">体检人次、预约量、异常检出率与套餐分布（FR-29）</p>
    </div>

    <el-row :gutter="16">
      <el-col :span="6" v-for="s in kpis" :key="s.label">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-value">{{ s.value }}</div>
          <div class="stat-label">{{ s.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:18px">
      <el-col :span="12">
        <el-card>
          <template #header><span class="card-title">预约状态分布</span></template>
          <div ref="pieEl" style="height:300px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span class="card-title">套餐预约量 TOP</span></template>
          <div ref="barEl" style="height:300px"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:18px">
      <template #header><span class="card-title">统计明细</span></template>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item v-for="(v,k) in data" :key="k" :label="labelMap[k]||k">{{ v }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { adminApi } from '../../api'

const data = ref({})
const pieEl = ref(null)
const barEl = ref(null)
let pieChart, barChart

const labelMap = {
  patients: '患者总数', appointments: '预约总数', waitingAppointments: '待体检',
  cancelledAppointments: '已取消', examRecords: '体检记录', publishedReports: '已发布报告',
  resultCount: '结果明细', abnormalRate: '异常检出率', packageCount: '套餐数'
}
const kpis = computed(() => [
  { label: '患者总数', value: data.value.patients ?? '—' },
  { label: '预约总数', value: data.value.appointments ?? '—' },
  { label: '已发布报告', value: data.value.publishedReports ?? '—' },
  { label: '异常检出率', value: data.value.abnormalRate ?? '—' }
])

function render() {
  if (pieEl.value) {
    pieChart = echarts.init(pieEl.value)
    pieChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0 },
      series: [{
        type: 'pie', radius: '60%',
        data: [
          { value: data.value.waitingAppointments || 0, name: '待体检' },
          { value: data.value.publishedReports || 0, name: '已发布' },
          { value: data.value.cancelledAppointments || 0, name: '已取消' }
        ]
      }]
    })
  }
  if (barEl.value) {
    barChart = echarts.init(barEl.value)
    const dist = data.value.packageDistribution || {}
    barChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: Object.keys(dist) },
      yAxis: { type: 'value' },
      series: [{ type: 'bar', data: Object.values(dist), itemStyle: { color: '#0d9488' } }]
    })
  }
}

async function load() {
  data.value = await adminApi.statistics()
  await nextTick()
  render()
}

function onResize() { pieChart?.resize(); barChart?.resize() }
onMounted(() => { load(); window.addEventListener('resize', onResize) })
onBeforeUnmount(() => { window.removeEventListener('resize', onResize); pieChart?.dispose(); barChart?.dispose() })
</script>

<style scoped>
.stat-card { text-align: center; }
.stat-value { font-size: 30px; font-weight: 700; color: #0d9488; }
.stat-label { font-size: 13px; color: #6b7280; }
.card-title { font-weight: 600; color: #0f766e; }
</style>
