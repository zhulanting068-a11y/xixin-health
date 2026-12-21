<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">AI 助手</h2>
      <p class="page-desc">导诊 / 报告解读 / 健康咨询三角色，含会话记忆与离线降级（AI 演示）</p>
    </div>
    <el-row :gutter="16">
      <el-col :span="17">
        <el-card>
          <template #header>
            <div class="between">
              <span class="card-title">对话</span>
              <div>
                <el-select v-model="role" size="small" style="width:150px" @change="clearChat">
                  <el-option label="导诊助手" value="guide" />
                  <el-option label="报告解读" value="report" />
                  <el-option label="健康咨询" value="health" />
                </el-select>
                <el-button size="small" style="margin-left:8px" @click="clearChat">清空</el-button>
              </div>
            </div>
          </template>
          <div ref="chatBox" class="chat-box">
            <el-empty v-if="!messages.length" description="输入问题开始对话，例如：如何预约体检？" :image-size="60" />
            <div v-for="(m,i) in messages" :key="i" class="msg" :class="m.role==='user'?'mine':''">
              <div class="bubble">{{ m.text }}</div>
            </div>
          </div>
          <div class="chat-input">
            <el-input v-model="input" placeholder="请输入问题，回车发送" @keyup.enter="send">
              <template #append><el-button type="primary" :loading="loading" @click="send">发送</el-button></template>
            </el-input>
          </div>
        </el-card>
      </el-col>
      <el-col :span="7">
        <el-card>
          <template #header><span class="card-title">运行模式</span></template>
          <el-descriptions :column="1" size="small" border v-if="status">
            <el-descriptions-item label="模式">{{ status.mode }}</el-descriptions-item>
            <el-descriptions-item label="说明">{{ status.detail || status.description || '—' }}</el-descriptions-item>
            <el-descriptions-item label="角色">
              <el-tag v-for="r in (status.roles||[])" :key="r" size="small" style="margin:2px">{{ r }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
          <el-alert style="margin-top:12px" type="info" :closable="false" show-icon
            title="未配置 DeepSeek Key 时自动使用本地规则引擎，可离线演示。" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { aiApi } from '../api'

const role = ref('guide')
const input = ref('')
const messages = ref([])
const loading = ref(false)
const status = ref(null)
const chatBox = ref(null)
const sessionId = ref('web-' + Date.now())

async function loadStatus() {
  try { status.value = await aiApi.status() } catch { /* 忽略 */ }
}

async function send() {
  const text = input.value.trim()
  if (!text || loading.value) return
  messages.value.push({ role: 'user', text })
  input.value = ''
  loading.value = true
  try {
    const r = await aiApi.chat({ sessionId: sessionId.value, role: role.value, message: text })
    messages.value.push({ role: 'assistant', text: r.answer || r.message || JSON.stringify(r) })
  } catch (e) {
    messages.value.push({ role: 'assistant', text: '抱歉，服务暂时不可用：' + (e.message || '未知错误') })
  } finally {
    loading.value = false
    await nextTick()
    if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
  }
}

function clearChat() {
  messages.value = []
  sessionId.value = 'web-' + Date.now()
}

onMounted(loadStatus)
</script>

<style scoped>
.between { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-weight: 600; color: #0f766e; }
.chat-box { height: 420px; overflow-y: auto; padding: 10px; background: #f8fafc; border-radius: 8px; }
.msg { display: flex; margin-bottom: 12px; }
.msg.mine { justify-content: flex-end; }
.bubble { max-width: 76%; padding: 10px 14px; border-radius: 12px; background: #fff; font-size: 13px;
  line-height: 1.6; white-space: pre-wrap; box-shadow: 0 1px 2px rgba(0,0,0,.05); }
.msg.mine .bubble { background: #0d9488; color: #fff; }
.chat-input { margin-top: 12px; }
</style>
