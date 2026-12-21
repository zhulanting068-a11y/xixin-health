<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">到检登记</h2>
      <p class="page-desc">核对预约信息与缴费状态，生成体检号与指引单（FR-17）</p>
    </div>

    <el-card style="margin-bottom:16px">
      <el-row :gutter="12" align="middle">
        <el-col :span="8">
          <el-input v-model="keyword" placeholder="输入预约单号，如 10001">
            <template #prepend>预约单号</template>
          </el-input>
        </el-col>
        <el-col :span="4">
          <el-button type="primary" @click="checkIn">核对并登记</el-button>
        </el-col>
      </el-row>
      <div class="tip">登记后生成形如 TJ20261221xxx 的体检号与条码。缴费状态为「待支付」的预约会给出提示。</div>
    </el-card>

    <el-card>
      <template #header>
        <span class="card-title">待体检预约清单</span>
        <el-tag style="margin-left:10px" size="small">共 {{ pending.length }} 条</el-tag>
      </template>
      <el-table :data="pending" v-loading="loading" size="small" stripe>
        <el-table-column prop="id" label="预约单号" width="110" />
        <el-table-column label="患者" min-width="150">
          <template #default="{ row }">{{ row.patientName }}（{{ row.patientId }}）</template>
        </el-table-column>
        <el-table-column prop="packageName" label="套餐" min-width="160" />
        <el-table-column label="预约日期时段" min-width="180">
          <template #default="{ row }">{{ row.examDate }} {{ row.timeSlot }}</template>
        </el-table-column>
        <el-table-column label="缴费状态" width="110">
          <template #default="{ row }">
            <el-tag :type="paidMap[row.id] === '已支付' ? 'success' : 'warning'" size="small">
              {{ paidMap[row.id] || '待支付' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="doCheckIn(row.id)">到检登记</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showResult" title="到检登记成功 · 体检指引单" width="480px">
      <template v-if="lastRecord">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="体检号"><b style="color:#0d9488;font-size:16px">{{ lastRecord.id }}</b></el-descriptions-item>
          <el-descriptions-item label="患者">{{ lastRecord.patientName }}</el-descriptions-item>
          <el-descriptions-item label="体检日期">{{ lastRecord.examDate }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ lastRecord.status }}</el-descriptions-item>
        </el-descriptions>
        <el-alert style="margin-top:14px" type="info" :closable="false" show-icon
          title="请持本人身份证至各科室依次完成检查；抽血与腹部超声需空腹。" />
        <div class="barcode">| ||| {{ lastRecord.id }} ||| |</div>
      </template>
      <template #footer><el-button type="primary" @click="showResult=false">知道了</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { doctorApi } from '../../api'

const pending = ref([])
const paidMap = ref({})
const keyword = ref('')
const loading = ref(false)
const showResult = ref(false)
const lastRecord = ref(null)

async function load() {
  loading.value = true
  try {
    pending.value = await doctorApi.pending()
    // 缴费状态（若医生端接口返回则映射）
    try {
      const pays = await doctorApi.payments()
      const map = {}
      ;(pays || []).forEach(p => { map[p.appointmentId] = p.status })
      paidMap.value = map
    } catch { /* 静默 */ }
  } finally {
    loading.value = false
  }
}

async function doCheckIn(id) {
  if (!id) return ElMessage.warning('请输入预约单号')
  const payStatus = paidMap.value[id]
  if (payStatus && payStatus !== '已支付') {
    try {
      await ElMessageBox.confirm(`该预约缴费状态为「${payStatus}」，确认仍要登记？`, '缴费提醒', { type: 'warning' })
    } catch { return }
  }
  try {
    const r = await doctorApi.checkIn(id)
    lastRecord.value = r.record
    showResult.value = true
    ElMessage.success('登记成功，体检号 ' + r.record.id)
    load()
  } catch { /* 请求封装已提示 */ }
}

function checkIn() { doCheckIn(Number(keyword.value)) }

onMounted(load)
</script>

<style scoped>
.card-title { font-weight: 600; color: #0f766e; }
.tip { color: #94a3b8; font-size: 12px; margin-top: 8px; }
.barcode { text-align: center; font-family: monospace; font-size: 20px; letter-spacing: 3px;
  margin-top: 14px; padding: 12px; border: 1px dashed #d1d5db; border-radius: 6px; }
</style>
