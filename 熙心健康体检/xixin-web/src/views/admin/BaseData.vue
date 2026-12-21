<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">基础数据</h2>
      <p class="page-desc">套餐、项目、危急值规则与医生账号维护（FR-30）</p>
    </div>

    <el-card style="margin-bottom:16px">
      <template #header>
        <div class="between">
          <span class="card-title">体检套餐（{{ pkgs.length }}）</span>
          <el-button type="primary" size="small" @click="showAdd=true">新增套餐</el-button>
        </div>
      </template>
      <el-table :data="pkgs" size="small" stripe max-height="300">
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="name" label="名称" min-width="160" />
        <el-table-column prop="type" label="类型" width="90" />
        <el-table-column prop="genderLimit" label="适用性别" width="100" />
        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }">￥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="项目数" width="90">
          <template #default="{ row }">{{ (row.itemIds||[]).length }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header><span class="card-title">危急值规则（{{ rules.length }}）</span></template>
          <el-table :data="rules" size="small" stripe>
            <el-table-column prop="itemName" label="项目" />
            <el-table-column label="下限" width="80"><template #default="{row}">{{ row.low }}</template></el-table-column>
            <el-table-column label="上限" width="80"><template #default="{row}">{{ row.high }}</template></el-table-column>
            <el-table-column prop="message" label="提示语" min-width="180" show-overflow-tooltip />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span class="card-title">医生账号（{{ doctors.length }}）</span></template>
          <el-table :data="doctors" size="small" stripe max-height="260">
            <el-table-column prop="username" label="账号" width="100" />
            <el-table-column prop="name" label="姓名" width="100" />
            <el-table-column prop="role" label="角色" width="110" />
            <el-table-column prop="dept" label="科室" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showAdd" title="新增套餐" width="440px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width:100%">
            <el-option v-for="t in ['入职','常规','专项','深度']" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="价格"><el-input-number v-model="form.price" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="适用性别">
          <el-select v-model="form.genderLimit" style="width:100%">
            <el-option v-for="g in ['不限','男','女']" :key="g" :label="g" :value="g" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAdd=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api'

const pkgs = ref([])
const rules = ref([])
const doctors = ref([])
const items = ref([])
const showAdd = ref(false)
const form = ref({ name: '', type: '常规', price: 299, genderLimit: '不限' })

async function load() {
  const d = await adminApi.baseData()
  pkgs.value = d.packages || []
  rules.value = d.criticalRules || []
  doctors.value = d.doctors || []
  items.value = d.items || []
}

async function save() {
  if (!form.value.name) return ElMessage.warning('请输入套餐名称')
  await adminApi.addPackage(form.value)
  ElMessage.success('套餐已新增')
  showAdd.value = false
  form.value = { name: '', type: '常规', price: 299, genderLimit: '不限' }
  load()
}

onMounted(load)
</script>

<style scoped>
.between { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-weight: 600; color: #0f766e; }
</style>
