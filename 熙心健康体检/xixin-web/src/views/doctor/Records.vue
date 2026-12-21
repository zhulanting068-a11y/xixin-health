<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">体检记录 / 总检</h2>
      <p class="page-desc">分科录入、科室小结、总检汇总、两级审核与报告发布（FR-18~27）</p>
    </div>

    <el-row :gutter="16">
      <el-col :span="8">
        <el-card>
          <template #header><span class="card-title">体检记录</span></template>
          <el-input v-model="keyword" placeholder="体检号 / 姓名" clearable style="margin-bottom:10px"
            @keyup.enter="loadRecords" @clear="loadRecords">
            <template #append><el-button @click="loadRecords">查询</el-button></template>
          </el-input>
          <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width:100%;margin-bottom:10px" @change="loadRecords">
            <el-option v-for="s in ['在检','待总检','待审核','已发布']" :key="s" :label="s" :value="s" />
          </el-select>
          <div v-loading="loading" class="record-list">
            <div v-for="r in records" :key="r.id" class="record-item"
                 :class="{ active: currentId === r.id }" @click="selectRecord(r.id)">
              <div class="ri-top"><b>{{ r.id }}</b><el-tag size="small" :type="statusType(r.status)">{{ r.status }}</el-tag></div>
              <div class="ri-sub">{{ r.patientName }} · {{ r.examDate }}</div>
              <div class="ri-progress">进度 {{ r.filled || 0 }}/{{ r.total || 0 }}</div>
            </div>
            <el-empty v-if="!records.length" description="无体检记录" :image-size="50" />
          </div>
        </el-card>
      </el-col>

      <el-col :span="16">
        <el-card v-if="currentId">
          <template #header>
            <div class="between">
              <span class="card-title">{{ currentId }} · {{ detail.patientName }} · {{ detail.status }}</span>
              <el-button-group>
                <el-button size="small" @click="activeTab='input'">分科录入</el-button>
                <el-button size="small" @click="activeTab='summary'">总检汇总</el-button>
                <el-button size="small" @click="activeTab='audit'">审核发布</el-button>
              </el-button-group>
            </div>
          </template>

          <!-- 分科录入 -->
          <div v-if="activeTab==='input'">
            <el-alert style="margin-bottom:12px" type="info" :closable="false" show-icon
              title="按本科室模板录入结果；数值型超参考范围自动判定偏高/偏低，命中危急值规则将标记「危急」。" />
            <div class="filter-bar">
              <el-select v-model="deptFilter" placeholder="按科室筛选" clearable style="width:160px">
                <el-option v-for="d in depts" :key="d" :label="d" :value="d" />
              </el-select>
              <span class="muted">共 {{ filteredItems.length }} 项，已录入 {{ filledCount }} 项</span>
            </div>
            <el-table :data="filteredItems" size="small" max-height="380" stripe>
              <el-table-column prop="id" label="编号" width="70" />
              <el-table-column prop="name" label="项目" min-width="150" />
              <el-table-column prop="dept" label="科室" width="90" />
              <el-table-column prop="type" label="类型" width="80" />
              <el-table-column label="参考范围" width="130">
                <template #default="{ row }">{{ row.refRange || '—' }}</template>
              </el-table-column>
              <el-table-column label="结果值" width="150">
                <template #default="{ row }">
                  <el-input v-model="valueDraft[row.id]" size="small" :placeholder="row.type==='数值'?'数值':(row.type==='选择'?'正常/异常':'描述')" />
                </template>
              </el-table-column>
              <el-table-column label="录入" width="90" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="saveResult(row)">保存</el-button>
                </template>
              </el-table-column>
            </el-table>
            <div style="margin-top:12px">
              <el-button @click="genDeptSummary">生成各科小结</el-button>
              <span class="muted" style="margin-left:10px">已生成 {{ summaryCount }} 个科室小结</span>
            </div>
          </div>

          <!-- 总检汇总 -->
          <div v-if="activeTab==='summary'">
            <div v-loading="summaryLoading">
              <el-descriptions :column="3" border size="small" style="margin-bottom:14px">
                <el-descriptions-item label="已录入">{{ summaryData.filled }}/{{ summaryData.total }}</el-descriptions-item>
                <el-descriptions-item label="异常项">{{ summaryData.abnormalCount }}</el-descriptions-item>
                <el-descriptions-item label="缺失项">{{ summaryData.missing }}</el-descriptions-item>
              </el-descriptions>
              <h4>异常项（危急优先排序）</h4>
              <el-table :data="summaryData.abnormalItems || []" size="small" stripe>
                <el-table-column prop="itemName" label="项目" />
                <el-table-column prop="value" label="结果" width="110" />
                <el-table-column prop="flag" label="标识" width="100">
                  <template #default="{ row }"><span :class="flagClass(row.flag)">{{ row.flag }}</span></template>
                </el-table-column>
                <el-table-column prop="dept" label="科室" width="90" />
              </el-table>
              <h4 style="margin-top:16px">科室小结</h4>
              <div v-for="(text, dept) in summaryData.deptSummaries" :key="dept" class="summary-item">
                <b>{{ dept }}：</b>{{ text }}
              </div>
              <el-divider />
              <h4>总检结论与建议</h4>
              <el-form label-position="top" size="small">
                <el-form-item label="综述"><el-input v-model="conclusion.summary" type="textarea" :rows="2" /></el-form-item>
                <el-form-item label="结论"><el-input v-model="conclusion.conclusion" type="textarea" :rows="2" /></el-form-item>
                <el-form-item label="建议"><el-input v-model="conclusion.advice" type="textarea" :rows="3" /></el-form-item>
              </el-form>
              <el-button type="primary" @click="genConclusion">生成 / 保存总检结论</el-button>
            </div>
          </div>

          <!-- 审核发布 -->
          <div v-if="activeTab==='audit'">
            <el-alert style="margin-bottom:14px" type="warning" :closable="false" show-icon
              title="报告须完成全部项目录入、总检结论，并通过初审与终审后方可发布。" />
            <el-steps :active="auditStep" finish-status="success" style="margin-bottom:20px">
              <el-step title="总检结论" />
              <el-step title="初审" />
              <el-step title="终审" />
              <el-step title="发布" />
            </el-steps>
            <el-space wrap>
              <el-button @click="doAudit(1, true)">初审通过</el-button>
              <el-button @click="doAudit(1, false)">初审退回</el-button>
              <el-button @click="doAudit(2, true)">终审通过</el-button>
              <el-button type="primary" @click="publish">发布报告</el-button>
            </el-space>
            <el-divider />
            <h4>报告操作</h4>
            <el-space wrap>
              <el-button @click="printReport">打印 / 补打留痕</el-button>
              <el-button type="danger" plain @click="withdraw">撤销已发布报告</el-button>
            </el-space>
          </div>
        </el-card>

        <el-card v-else>
          <el-empty description="请从左侧选择一条体检记录" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { doctorApi } from '../../api'

const records = ref([])
const currentId = ref('')
const detail = ref({})
const keyword = ref('')
const statusFilter = ref('')
const loading = ref(false)
const activeTab = ref('input')
const depts = ['内科', '外科', '检验科', '影像科', '五官科', '心电科']
const deptFilter = ref('')
const valueDraft = ref({})
const summaryData = ref({})
const summaryLoading = ref(false)
const conclusion = ref({ summary: '', conclusion: '', advice: '' })
const auditStep = ref(0)

const filteredItems = computed(() => {
  const items = detail.value.items || []
  return deptFilter.value ? items.filter(i => i.dept === deptFilter.value) : items
})
const filledCount = computed(() => (detail.value.items || []).filter(i => i.value != null && i.value !== '').length)
const summaryCount = computed(() => Object.keys(summaryData.value.deptSummaries || {}).length)

function statusType(s) {
  return s === '已发布' ? 'success' : s === '在检' ? 'primary' : s === '待总检' ? 'warning' : 'info'
}
function flagClass(f) {
  return f === '危急' ? 'text-danger' : f === '偏高' || f === '偏低' ? 'text-warn' : 'text-ok'
}

async function loadRecords() {
  loading.value = true
  try {
    records.value = await doctorApi.records({ keyword: keyword.value, status: statusFilter.value })
  } finally { loading.value = false }
}

async function selectRecord(id) {
  currentId.value = id
  activeTab.value = 'input'
  deptFilter.value = ''
  try {
    detail.value = await doctorApi.record(id)
    const draft = {}
    ;(detail.value.items || []).forEach(i => { draft[i.id] = i.value })
    valueDraft.value = draft
    await loadSummary()
    // 回填已有结论
    const s = await doctorApi.summary(id)
    if (s && s.report) {
      conclusion.value = {
        summary: s.report.summary || '', conclusion: s.report.conclusion || '', advice: s.report.advice || ''
      }
    }
  } catch { /* 封装已提示 */ }
}

async function loadSummary() {
  summaryLoading.value = true
  try { summaryData.value = await doctorApi.summary(currentId.value) }
  finally { summaryLoading.value = false }
}

async function saveResult(row) {
  const v = valueDraft.value[row.id]
  if (v == null || v === '') return ElMessage.warning('请输入结果值')
  try {
    await doctorApi.saveResult({ recordId: currentId.value, itemId: row.id, value: String(v) })
    ElMessage.success('已保存：' + row.name)
    selectRecord(currentId.value)
  } catch { /* 提示已处理 */ }
}

async function genDeptSummary() {
  try {
    await doctorApi.deptSummary({ recordId: currentId.value })
    ElMessage.success('科室小结已生成')
    await loadSummary()
  } catch { /* 提示已处理 */ }
}

async function genConclusion() {
  try {
    const r = await doctorApi.conclusion({
      recordId: currentId.value,
      summary: conclusion.value.summary,
      conclusion: conclusion.value.conclusion,
      advice: conclusion.value.advice
    })
    ElMessage.success('总检结论已保存，报告号 ' + r.reportId)
    auditStep.value = 1
  } catch { /* 提示已处理 */ }
}

async function doAudit(level, pass) {
  try {
    const r = await doctorApi.audit({ recordId: currentId.value, level, pass, opinion: '' })
    ElMessage.success(`level=${level} ${pass ? '通过' : '退回'}：${r.recordStatus}`)
    if (pass) auditStep.value = level + 1
    selectRecord(currentId.value)
  } catch { /* 提示已处理 */ }
}

async function publish() {
  try {
    await ElMessageBox.confirm('确认发布报告？发布后患者端即可查看。', '提示', { type: 'warning' })
    await doctorApi.publish(currentId.value)
    ElMessage.success('报告已发布')
    auditStep.value = 4
    loadRecords()
  } catch { /* 提示已处理 */ }
}

async function printReport() {
  try {
    const r = await doctorApi.printReport(currentReportId())
    ElMessage.success('打印留痕成功，累计 ' + r.printCount + ' 次')
  } catch (e) { ElMessage.warning('请先发布报告再打印') }
}

function currentReportId() {
  return summaryData.value.reportId || (summaryData.value.report && summaryData.value.report.id) || 0
}

async function withdraw() {
  try {
    const { value } = await ElMessageBox.prompt('请输入撤销原因', '撤销已发布报告', {
      inputPlaceholder: '如：结果录入有误需修订'
    })
    const rid = currentReportId()
    if (!rid) return ElMessage.warning('未找到报告编号')
    await doctorApi.withdraw(rid, value)
    ElMessage.success('报告已撤销，可重新审核发布')
    auditStep.value = 0
    selectRecord(currentId.value)
  } catch { /* 提示已处理 */ }
}

onMounted(loadRecords)
</script>

<style scoped>
.card-title { font-weight: 600; color: #0f766e; }
.between { display: flex; align-items: center; justify-content: space-between; }
.muted { color: #94a3b8; font-size: 12px; }
.filter-bar { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.record-list { max-height: 560px; overflow-y: auto; }
.record-item { padding: 10px 12px; border: 1px solid #e5e7eb; border-radius: 8px; margin-bottom: 8px; cursor: pointer; }
.record-item:hover { border-color: #0d9488; }
.record-item.active { border-color: #0d9488; background: #f0fdfa; }
.ri-top { display: flex; justify-content: space-between; align-items: center; font-size: 13px; }
.ri-sub { color: #6b7280; font-size: 12px; margin-top: 4px; }
.ri-progress { color: #0d9488; font-size: 11px; margin-top: 4px; }
.summary-item { padding: 6px 0; font-size: 13px; border-bottom: 1px dashed #f0f0f0; }
</style>
