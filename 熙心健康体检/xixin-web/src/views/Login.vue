<template>
  <div class="login-wrap">
    <el-card class="login-card" shadow="always">
      <div class="login-logo">🏥</div>
      <div class="login-title">东软体检报告管理系统</div>
      <div class="login-sub">熙心健康体检中心 · 医生</div>

      <el-form :model="form" label-width="72px" @keyup.enter="submit">
        <el-form-item label="工号">
          <el-input v-model="form.username" placeholder="如 nurse / chief1 / doctor1" clearable>
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="演示密码 123" show-password>
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width:100%" :loading="loading" @click="submit">登 录</el-button>
        </el-form-item>
      </el-form>

      <el-alert type="info" :closable="false" show-icon>
        <template #title>
          演示账号：医生 <b>nurse / chief1 / doctor1~6</b>，系统管理 <b>zzj</b>，密码均为 <b>123</b>
        </template>
      </el-alert>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { authApi } from '../api'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const user = useUserStore()
const loading = ref(false)
const form = ref({ username: '', password: '' })

async function submit() {
  if (!form.value.username || !form.value.password) {
    return ElMessage.warning('请输入工号和密码')
  }
  loading.value = true
  try {
    let data
    let role = 'doctor'
    try {
      // 医生/护士直接以「医生」身份进入东软体检报告管理系统
      data = await authApi.doctorLogin(form.value.username, form.value.password, { silent: true })
    } catch (e) {
      const msg = (e && e.message) || ''
      // 系统管理属于同一套系统，管理员账号从同一个登录界面进入（后端 doctor/login 会提示转管理端）
      if (msg.indexOf('管理端') >= 0 || msg.indexOf('管理员') >= 0) {
        data = await authApi.adminLogin(form.value.username, form.value.password)
        role = 'admin'
      } else {
        ElMessage.error(msg || '登录失败')
        return
      }
    }
    user.setLogin(data.token, data.doctor || data.user || data, role)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/dashboard')
  } catch {
    // 业务错误已由请求拦截器统一提示
  } finally {
    loading.value = false
  }
}
</script>
