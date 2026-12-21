<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">账号权限</h2>
      <p class="page-desc">查看角色权限矩阵与账号列表（按角色分配数据范围）</p>
    </div>
    <el-card>
      <el-table :data="accounts" size="small" stripe border>
        <el-table-column prop="id" label="编号" width="70" />
        <el-table-column prop="username" label="账号" width="110" />
        <el-table-column prop="name" label="姓名" width="110" />
        <el-table-column prop="role" label="角色" width="120">
          <template #default="{row}">
            <el-tag size="small" :type="roleType(row.role)">{{ row.role }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="dept" label="科室" width="100" />
        <el-table-column prop="entry" label="登录入口" width="130" />
        <el-table-column label="权限范围" min-width="260">
          <template #default="{row}">
            <el-tag v-for="p in row.permissions" :key="p" size="small" type="info" effect="plain" style="margin:2px">{{ p }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { adminApi } from '../../api'

const accounts = ref([])
function roleType(r) {
  return r === '系统管理员' ? 'danger' : r === '总检医生' ? 'warning' : r === '登记护士' ? 'info' : 'success'
}
onMounted(async () => { accounts.value = await adminApi.accounts() })
</script>

<style scoped>
</style>
